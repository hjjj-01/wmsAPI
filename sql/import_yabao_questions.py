# -*- coding: utf-8 -*-
"""
从「压包人员考核试卷.docx」解析题目，生成 exam_question 的导入 SQL。
用法: python import_yabao_questions.py <docx路径> <输出sql路径>
"""
import json
import re
import sys
import zipfile

DEPARTMENT = '压包'
CATEGORY = '压包人员考核'


def read_paragraphs(path):
    with zipfile.ZipFile(path) as z:
        xml = z.read('word/document.xml').decode('utf-8')
    paras = re.findall(r'<w:p[ >].*?</w:p>', xml, re.S)
    out = []
    for p in paras:
        # 处理换行 <w:br/>
        p = p.replace('<w:br/>', '\n')
        texts = re.findall(r'<w:t[^>]*>(.*?)</w:t>', p, re.S)
        t = ''.join(texts)
        t = (t.replace('&amp;', '&').replace('&lt;', '<').replace('&gt;', '>')
              .replace('&quot;', '"').replace('&apos;', "'"))
        out.append(t.strip())
    return out


def parse_answers(paras):
    """解析参考答案区，返回 {type: {num: answer}}"""
    start = None
    for i, t in enumerate(paras):
        if t.startswith('参考答案'):
            start = i
            break
    if start is None:
        raise RuntimeError('找不到参考答案区')

    single, multiple, judge = {}, {}, {}
    mode = None
    for t in paras[start:]:
        if '单项选择题' in t:
            mode = 'single'
            continue
        if '多项选择题' in t:
            mode = 'multiple'
            continue
        if '判断题' in t:
            mode = 'judge'
            continue
        if not t:
            continue
        if mode == 'single':
            # 1. D    2. A ...
            for num, ans in re.findall(r'(\d+)\s*[.、]\s*([A-D]+)', t):
                single[int(num)] = ans
        elif mode == 'multiple':
            m = re.match(r'^(\d+)\s*[.、]\s*([A-D]+)$', t)
            if m:
                multiple[int(m.group(1))] = m.group(2)
        elif mode == 'judge':
            for num, ans in re.findall(r'(\d+)\s*[.、]\s*([√×✓✗对错])', t):
                judge[int(num)] = '对' if ans in '√✓对' else '错'
    return {'single': single, 'multiple': multiple, 'judge': judge}


def normalize_title(t):
    t = re.sub(r'（\s+）', '（ ）', t)
    t = re.sub(r'\(\s+\)', '（ ）', t)
    return t.strip()


def parse_questions(paras, answers):
    questions = []
    mode = None
    cur = None
    for t in paras:
        if not t:
            continue
        if t.startswith('参考答案'):
            break
        if '单项选择题' in t:
            mode = 'single'
            continue
        if '多项选择题' in t:
            mode = 'multiple'
            continue
        if '判断题' in t:
            mode = 'judge'
            continue
        if mode is None:
            continue

        m_opt = re.match(r'^([A-D])[.、]\s*(.+)$', t)
        if m_opt and cur is not None and mode in ('single', 'multiple'):
            cur['options'].append(m_opt.group(2).strip())
            continue

        m_q = re.match(r'^(\d+)\s*[.、]\s*(.+)$', t)
        if m_q:
            if cur:
                questions.append(cur)
            cur = {
                'mode': mode,
                'num': int(m_q.group(1)),
                'title': normalize_title(m_q.group(2)),
                'options': []
            }
            if mode == 'judge':
                # 去掉行尾的括号
                cur['title'] = re.sub(r'[（(]\s*[）)]\s*$', '', cur['title']).strip()
            continue

        # 续行（题目太长被拆行）
        if cur is not None:
            if mode == 'judge':
                cur['title'] += t
            else:
                cur['title'] += t
    if cur:
        questions.append(cur)

    # 补答案与分值
    score_map = {'single': 2, 'multiple': 4, 'judge': 2}
    for q in questions:
        ans = answers[q['mode']].get(q['num'])
        if ans is None:
            raise RuntimeError('缺少答案: %s 第%d题' % (q['mode'], q['num']))
        q['answer'] = ans
        q['score'] = score_map[q['mode']]
        if q['mode'] == 'judge':
            q['options'] = []
        if q['mode'] in ('single', 'multiple') and len(q['options']) != 4:
            raise RuntimeError('选项数量异常(%d): %s 第%d题' % (len(q['options']), q['mode'], q['num']))
    return questions


def sql_escape(s):
    if s is None:
        return 'NULL'
    return "'" + s.replace('\\', '\\\\').replace("'", "''") + "'"


def main():
    docx = sys.argv[1]
    out = sys.argv[2]
    paras = read_paragraphs(docx)
    answers = parse_answers(paras)
    questions = parse_questions(paras, answers)

    lines = []
    lines.append('-- 压包人员考核试卷 题库导入')
    lines.append('-- 来源: %s' % docx)
    lines.append("DELETE FROM exam_question WHERE department='%s';" % DEPARTMENT)
    for q in questions:
        opts = json.dumps(q['options'], ensure_ascii=False) if q['options'] else ''
        lines.append(
            'INSERT INTO exam_question (type, title, options, answer, score, category, department, create_time, deleted) '
            'VALUES (%s, %s, %s, %s, %d, %s, %s, NOW(), 0);' % (
                sql_escape(q['mode']), sql_escape(q['title']), sql_escape(opts),
                sql_escape(q['answer']), q['score'], sql_escape(CATEGORY), sql_escape(DEPARTMENT)))
    with open(out, 'w', encoding='utf-8') as f:
        f.write('\n'.join(lines) + '\n')

    # 打印核对
    for q in questions:
        print('%s %2d [%s] %s' % (q['mode'], q['num'], q['answer'], q['title'][:40]))
        for i, o in enumerate(q['options']):
            print('      %s. %s' % ('ABCD'[i], o[:40]))
    print('--- 共 %d 题' % len(questions))
    for m in ('single', 'multiple', 'judge'):
        n = len([q for q in questions if q['mode'] == m])
        print('   %s: %d 题' % (m, n))


if __name__ == '__main__':
    main()
