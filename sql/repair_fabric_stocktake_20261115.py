"""Targeted recovery of stocktake overwrites. Default: read-only plan; --apply: guarded transaction.
Credentials are read from application.properties and never written to output.
"""
import argparse
import datetime as dt
import json
from collections import defaultdict
from decimal import Decimal
from pathlib import Path
from urllib.parse import urlsplit
import pymysql

ROOT = Path(__file__).resolve().parents[1]

def encode(value):
    if isinstance(value, bytes):
        return {'hex': value.hex()}
    if isinstance(value, (dt.datetime, dt.date, Decimal)):
        return str(value)
    raise TypeError(type(value).__name__)

def canonical(value):
    return json.loads(json.dumps(value, default=encode, ensure_ascii=False))

def write(path, value):
    with path.open('x', encoding='utf-8') as f:
        json.dump(value, f, default=encode, ensure_ascii=False, indent=2)
        f.flush()
        import os
        os.fsync(f.fileno())

def connect():
    p = {}
    for line in (ROOT / 'src/main/resources/application.properties').read_text(encoding='utf-8-sig').splitlines():
        line = line.strip()
        if line and not line.startswith(('#', '!')) and '=' in line:
            key, value = line.split('=', 1)
            p[key.strip()] = value.strip()
    url = urlsplit(p['spring.datasource.url'].removeprefix('jdbc:'))
    return pymysql.connect(host=url.hostname, port=url.port or 3306,
        user=p['spring.datasource.username'], password=p['spring.datasource.password'],
        database=url.path.lstrip('/'), charset='utf8mb4', connect_timeout=10,
        read_timeout=40, write_timeout=40, cursorclass=pymysql.cursors.DictCursor)

def fetch(q, sql, args=()):
    q.execute(sql, args)
    return q.fetchall()

def plan():
    directory = ROOT / 'backup' / ('fabric_stocktake_recovery_' + dt.datetime.now().strftime('%Y%m%d_%H%M%S'))
    directory.mkdir(parents=True, exist_ok=False)
    with connect() as c, c.cursor() as q:
        q.execute('START TRANSACTION WITH CONSISTENT SNAPSHOT, READ ONLY')
        target = fetch(q, "SELECT DATABASE() db, @@hostname host, @@port port")[0]
        engines = fetch(q, "SELECT TABLE_NAME,ENGINE FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME IN ('fabric_table','fabric_flow_table')")
        assert len(engines) == 2 and all(x['ENGINE'] == 'InnoDB' for x in engines), 'Transactional tables required'
        bad = fetch(q, "SELECT * FROM fabric_flow_table WHERE type='stocktake' ORDER BY fabric_flow_id")
        assert bad, 'No stocktake flow found'
        assert all(str(x['create_time']).startswith('2026-11-15 ') for x in bad), 'Unexpected flow date'
        codes = sorted({x['fabric_code'] for x in bad})
        marks = ','.join(['%s'] * len(codes))
        rows = fetch(q, 'SELECT * FROM fabric_table WHERE fabric_code IN (' + marks + ') ORDER BY fabric_id', codes)
        flows = fetch(q, 'SELECT * FROM fabric_flow_table WHERE fabric_code IN (' + marks + ') ORDER BY fabric_flow_id', codes)
        c.rollback()
    write(directory / 'before.json', {'target': target, 'fabric_table': rows, 'fabric_flow_table': flows})
    grouped = defaultdict(list)
    rows_by_code = defaultdict(list)
    for flow in flows: grouped[flow['fabric_code']].append(flow)
    for row in rows: rows_by_code[row['fabric_code']].append(row)
    changes, skipped = [], []
    for code in codes:
        try:
            assert len(rows_by_code[code]) == 1, 'Missing or duplicated fabric code'
            row = rows_by_code[code][0]
            events = grouped[code]
            stocktakes = [f for f in events if f['type'] == 'stocktake']
            assert all(f['create_time'] is not None and f['operator_weight'] is not None for f in stocktakes), 'Incomplete flow'
            first = min(f['create_time'] for f in stocktakes)
            last = max(f['create_time'] for f in stocktakes)
            assert not any(f['type'] != 'stocktake' and (f['create_time'] is None or f['create_time'] >= first) for f in events), 'Later normal operation'
            value = Decimal(row['fabric_weight'])
            difference = sum((Decimal(str(f['operator_weight'])) for f in stocktakes), Decimal(0))
            restored = value - difference
            assert value.is_finite() and restored.is_finite() and restored >= 0, 'Invalid restored value'
            assert value == value.quantize(Decimal('.01')) and 0 <= value <= Decimal('99999999.99'), 'Stocktake decimal overflow or precision loss'
            # Later correct stocktakes must not be overwritten by historical snapshots.
            keep = row['stocktake_time'] is not None and row['stocktake_time'] >= last and row['stocktake_number'] is not None
            assert keep or (row['stocktake_time'] is None and row['stocktake_number'] is None), 'Ambiguous existing stocktake fields'
            changes.append({'fabric_id': row['fabric_id'], 'fabric_code': code,
                'flow_count': len(stocktakes), 'difference': str(difference),
                'preserve_new_stocktake': keep,
                'before': row, 'flows': events,
                'after': {'fabric_weight': format(restored.normalize(), 'f'),
                    'stocktake_number': row['stocktake_number'] if keep else value,
                    'stocktake_time': row['stocktake_time'] if keep else last}})
        except (AssertionError, ValueError, ArithmeticError) as error:
            skipped.append({'fabric_code': code, 'reason': str(error)})
    write(directory / 'plan.json', {'target': target, 'changes': changes, 'skipped': skipped})
    print(json.dumps({'backup': str(directory), 'flow_count': len(bad), 'fabric_count': len(rows),
        'ready': len(changes), 'preserved_new_stocktakes': sum(x['preserve_new_stocktake'] for x in changes),
        'skipped': skipped, 'examples': [{k:x[k] for k in ('fabric_code','flow_count','difference','after')} for x in changes[:6]]}, default=encode))

def apply(path):
    directory = Path(path).resolve()
    assert directory.parent == (ROOT / 'backup').resolve(), 'Unexpected plan location'
    receipt = directory / 'applied.json'
    assert not receipt.exists() and not (directory / 'prepared.json').exists(), 'Already attempted; inspect receipt before retry'
    data = json.loads((directory / 'plan.json').read_text(encoding='utf-8'))
    changes = data['changes']
    assert changes, 'No candidates'
    applied, skipped = [], []
    with connect() as c, c.cursor() as q:
        q.execute('SET SESSION innodb_lock_wait_timeout=5')
        q.execute('SET TRANSACTION ISOLATION LEVEL READ COMMITTED')
        c.begin()
        assert fetch(q, 'SELECT DATABASE() db, @@hostname host, @@port port')[0] == data['target'], 'Database changed'
        ids = sorted(x['fabric_id'] for x in changes)
        marks = ','.join(['%s'] * len(ids))
        # Primary-key row locks block only affected materials while validating and updating.
        locked = fetch(q, 'SELECT * FROM fabric_table WHERE fabric_id IN (' + marks + ') ORDER BY fabric_id FOR UPDATE', ids)
        current = {x['fabric_id']: x for x in locked}
        codes = [x['fabric_code'] for x in changes]
        flows = fetch(q, 'SELECT * FROM fabric_flow_table WHERE fabric_code IN (' + marks + ') ORDER BY fabric_flow_id', codes)
        grouped = defaultdict(list)
        for flow in flows: grouped[flow['fabric_code']].append(flow)
        for item in changes:
            if canonical(current.get(item['fabric_id'])) != item['before'] or canonical(grouped[item['fabric_code']]) != item['flows']:
                skipped.append({'fabric_code': item['fabric_code'], 'reason': 'Changed since plan; not overwritten'})
                continue
            after = item['after']
            q.execute('UPDATE fabric_table SET fabric_weight=%s,stocktake_number=%s,stocktake_time=%s WHERE fabric_id=%s',
                (after['fabric_weight'], after['stocktake_number'], after['stocktake_time'], item['fabric_id']))
            assert q.rowcount == 1, 'Unexpected update count'
            actual = fetch(q, 'SELECT * FROM fabric_table WHERE fabric_id=%s', (item['fabric_id'],))[0]
            assert Decimal(actual['fabric_weight']) == Decimal(after['fabric_weight'])
            assert Decimal(actual['stocktake_number']) == Decimal(after['stocktake_number'])
            assert str(actual['stocktake_time']) == after['stocktake_time']
            for key, value in item['before'].items():
                if key not in after: assert canonical(actual[key]) == value, 'Unrelated field changed'
            applied.append({'fabric_id': item['fabric_id'], 'fabric_code': item['fabric_code'], 'after': actual})
        # Durable precommit receipt permits recovery even if connection drops during commit.
        write(directory / 'prepared.json', {'applied': applied, 'skipped': skipped})
        c.commit()
        write(receipt, {'committed': True, 'applied_count': len(applied), 'skipped': skipped})
    print(json.dumps({'committed': True, 'updated': len(applied), 'skipped': skipped, 'receipt': str(receipt)}))

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--apply', metavar='BACKUP_DIRECTORY')
    args = parser.parse_args()
    if args.apply: apply(args.apply)
    else: plan()
