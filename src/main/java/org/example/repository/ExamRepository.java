package org.example.repository;

import org.example.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class ExamRepository {
    /** 部门默认值：未指定部门的历史题目统一归入质检。 */
    public static final String DEFAULT_DEPARTMENT = "质检";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** 题库行 -> 实体，统一带出部门字段。 */
    private ExamQuestion mapQuestion(java.sql.ResultSet rs) throws java.sql.SQLException {
        ExamQuestion q = new ExamQuestion();
        q.setId(rs.getInt("id"));
        q.setType(rs.getString("type"));
        q.setTitle(rs.getString("title"));
        q.setOptions(rs.getString("options"));
        q.setAnswer(rs.getString("answer"));
        q.setScore(rs.getInt("score"));
        q.setCategory(rs.getString("category"));
        q.setDepartment(rs.getString("department"));
        return q;
    }

    // ==================== 题库管理 ====================

    public int addQuestion(ExamQuestion q) {
        String sql = "insert into exam_question (type, title, options, answer, score, category, department) values (?,?,?,?,?,?,?)";
        return jdbcTemplate.update(sql, q.getType(), q.getTitle(), q.getOptions(), q.getAnswer(), q.getScore(), q.getCategory(),
                (q.getDepartment() == null || q.getDepartment().trim().isEmpty()) ? DEFAULT_DEPARTMENT : q.getDepartment().trim());
    }

    public int updateQuestion(ExamQuestion q) {
        String sql = "update exam_question set type=?, title=?, options=?, answer=?, score=?, category=?, department=? where id=?";
        return jdbcTemplate.update(sql, q.getType(), q.getTitle(), q.getOptions(), q.getAnswer(), q.getScore(), q.getCategory(),
                (q.getDepartment() == null || q.getDepartment().trim().isEmpty()) ? DEFAULT_DEPARTMENT : q.getDepartment().trim(), q.getId());
    }

    public int deleteQuestion(Integer id) {
        return jdbcTemplate.update("update exam_question set deleted=1 where id=?", id);
    }

    public List<ExamQuestion> listQuestions(String type, String keyword, Integer pageNum, Integer pageSize) {
        return listQuestions(type, keyword, null, pageNum, pageSize);
    }

    /** 按题型 / 关键词 / 部门分页查询题库。department 为空表示不限部门。 */
    public List<ExamQuestion> listQuestions(String type, String keyword, String department, Integer pageNum, Integer pageSize) {
        StringBuilder sql = new StringBuilder("select * from exam_question where deleted=0");
        List<Object> params = new ArrayList<>();
        if (type != null && !type.isEmpty()) {
            sql.append(" and type=?");
            params.add(type);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" and title like concat('%',?,'%')");
            params.add(keyword);
        }
        if (department != null && !department.trim().isEmpty()) {
            sql.append(" and department=?");
            params.add(department.trim());
        }
        sql.append(" order by id desc limit ?,?");
        params.add((pageNum - 1) * pageSize);
        params.add(pageSize);
        return jdbcTemplate.query(sql.toString(), params.toArray(), (rs, rowNum) -> mapQuestion(rs));
    }

    public int countQuestions(String type, String keyword) {
        return countQuestions(type, keyword, null);
    }

    public int countQuestions(String type, String keyword, String department) {
        StringBuilder sql = new StringBuilder("select count(*) from exam_question where deleted=0");
        List<Object> params = new ArrayList<>();
        if (type != null && !type.isEmpty()) {
            sql.append(" and type=?");
            params.add(type);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" and title like concat('%',?,'%')");
            params.add(keyword);
        }
        if (department != null && !department.trim().isEmpty()) {
            sql.append(" and department=?");
            params.add(department.trim());
        }
        Integer n = jdbcTemplate.queryForObject(sql.toString(), params.toArray(), Integer.class);
        return n == null ? 0 : n;
    }

    public ExamQuestion getQuestionById(Integer id) {
        List<ExamQuestion> list = jdbcTemplate.query("select * from exam_question where id=? and deleted=0",
                new Object[]{id}, (rs, rowNum) -> mapQuestion(rs));
        return list.isEmpty() ? null : list.get(0);
    }

    public List<ExamQuestion> getQuestionsByIds(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) return new ArrayList<>();
        StringBuilder sql = new StringBuilder("select * from exam_question where deleted=0 and id in (");
        for (int i = 0; i < ids.size(); i++) {
            sql.append("?");
            if (i < ids.size() - 1) sql.append(",");
        }
        sql.append(")");
        return jdbcTemplate.query(sql.toString(), ids.toArray(), (rs, rowNum) -> mapQuestion(rs));
    }

    public List<ExamQuestion> getRandomQuestions(String type, int limit) {
        return getRandomQuestions(type, null, limit);
    }

    /** 随机抽题，可按部门限定题库范围。 */
    public List<ExamQuestion> getRandomQuestions(String type, String department, int limit) {
        StringBuilder sql = new StringBuilder("select * from exam_question where deleted=0 and type=?");
        List<Object> params = new ArrayList<>();
        params.add(type);
        if (department != null && !department.trim().isEmpty()) {
            sql.append(" and department=?");
            params.add(department.trim());
        }
        sql.append(" order by rand() limit ?");
        params.add(limit);
        return jdbcTemplate.query(sql.toString(), params.toArray(), (rs, rowNum) -> mapQuestion(rs));
    }

    // ==================== 考试管理 ====================

    public int addPaper(ExamPaper p) {
        String sql = "insert into exam_paper (title, duration, total_score, pass_score, status, warehouse_id, department) values (?,?,?,?,?,?,?)";
        return jdbcTemplate.update(sql, p.getTitle(), p.getDuration(), p.getTotalScore(), p.getPassScore(), p.getStatus(), p.getWarehouseId(), p.getDepartment());
    }

    public Integer addPaperAndGetId(ExamPaper p) {
        String sql = "insert into exam_paper (title, duration, total_score, pass_score, status, warehouse_id, department) values (?,?,?,?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            java.sql.PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, p.getTitle());
            ps.setObject(2, p.getDuration());
            ps.setObject(3, p.getTotalScore());
            ps.setObject(4, p.getPassScore());
            ps.setObject(5, p.getStatus());
            ps.setObject(6, p.getWarehouseId());
            ps.setString(7, p.getDepartment());
            return ps;
        }, keyHolder);
        return keyHolder.getKey() == null ? null : keyHolder.getKey().intValue();
    }

    public Integer getLastInsertId() {
        return jdbcTemplate.queryForObject("select last_insert_id()", Integer.class);
    }

    public int updatePaper(ExamPaper p) {
        StringBuilder sql = new StringBuilder("update exam_paper set ");
        List<Object> params = new ArrayList<>();
        boolean hasSet = false;
        if (p.getTitle() != null) {
            sql.append("title=?");
            params.add(p.getTitle());
            hasSet = true;
        }
        if (p.getDuration() != null) {
            if (hasSet) sql.append(", ");
            sql.append("duration=?");
            params.add(p.getDuration());
            hasSet = true;
        }
        if (p.getTotalScore() != null) {
            if (hasSet) sql.append(", ");
            sql.append("total_score=?");
            params.add(p.getTotalScore());
            hasSet = true;
        }
        if (p.getPassScore() != null) {
            if (hasSet) sql.append(", ");
            sql.append("pass_score=?");
            params.add(p.getPassScore());
            hasSet = true;
        }
        if (p.getStatus() != null) {
            if (hasSet) sql.append(", ");
            sql.append("status=?");
            params.add(p.getStatus());
            hasSet = true;
        }
        if (p.getWarehouseId() != null) {
            if (hasSet) sql.append(", ");
            sql.append("warehouse_id=?");
            params.add(p.getWarehouseId());
            hasSet = true;
        }
        if (p.getDepartment() != null && !p.getDepartment().trim().isEmpty()) {
            if (hasSet) sql.append(", ");
            sql.append("department=?");
            params.add(p.getDepartment().trim());
            hasSet = true;
        }
        if (!hasSet) return 0;
        sql.append(" where id=?");
        params.add(p.getId());
        return jdbcTemplate.update(sql.toString(), params.toArray());
    }

    public int deletePaper(Integer id) {
        return jdbcTemplate.update("update exam_paper set deleted=1 where id=?", id);
    }

    public List<ExamPaper> listPapers(Integer status, Integer pageNum, Integer pageSize) {
        StringBuilder sql = new StringBuilder("select * from exam_paper where deleted=0");
        List<Object> params = new ArrayList<>();
        if (status != null) {
            sql.append(" and status=?");
            params.add(status);
        }
        sql.append(" order by id desc limit ?,?");
        params.add((pageNum - 1) * pageSize);
        params.add(pageSize);
        return jdbcTemplate.query(sql.toString(), params.toArray(), (rs, rowNum) -> {
            ExamPaper p = new ExamPaper();
            p.setId(rs.getInt("id"));
            p.setWarehouseId((Integer) rs.getObject("warehouse_id"));
            p.setTitle(rs.getString("title"));
            p.setDuration(rs.getInt("duration"));
            p.setTotalScore(rs.getInt("total_score"));
            p.setPassScore(rs.getInt("pass_score"));
            p.setStatus(rs.getInt("status"));
            p.setQuestionCount(rs.getInt("question_count"));
            p.setCreateTime(rs.getString("create_time"));
            return p;
        });
    }

    public int countPapers(Integer status) {
        StringBuilder sql = new StringBuilder("select count(*) from exam_paper where deleted=0");
        List<Object> params = new ArrayList<>();
        if (status != null) {
            sql.append(" and status=?");
            params.add(status);
        }
        return jdbcTemplate.queryForObject(sql.toString(), params.toArray(), Integer.class);
    }

    public ExamPaper getPaperById(Integer id) {
        List<ExamPaper> list = jdbcTemplate.query("select * from exam_paper where id=? and deleted=0",
                new Object[]{id}, (rs, rowNum) -> {
                    ExamPaper p = new ExamPaper();
                    p.setId(rs.getInt("id"));
                    p.setWarehouseId((Integer) rs.getObject("warehouse_id"));
                    p.setTitle(rs.getString("title"));
                    p.setDuration(rs.getInt("duration"));
            p.setTotalScore(rs.getInt("total_score"));
            p.setPassScore(rs.getInt("pass_score"));
                    p.setStatus(rs.getInt("status"));
                    p.setQuestionCount(rs.getInt("question_count"));
                    return p;
                });
        return list.isEmpty() ? null : list.get(0);
    }

    public int updatePaperQuestionCount(Integer paperId, int count) {
        return jdbcTemplate.update("update exam_paper set question_count=? where id=?", count, paperId);
    }

    /** 按仓库分页查询考试；warehouseId 为空时保留旧版全局查询行为。 */
    public List<ExamPaper> listPapers(Integer status, Integer pageNum, Integer pageSize, Integer warehouseId) {
        return listPapers(status, pageNum, pageSize, warehouseId, null);
    }

    /**
     * 按仓库 + 部门可见性查询考试。
     * department 非空时：本部门卷 + 部门为空的历史通用卷可见（避免老数据被锁死）。
     */
    public List<ExamPaper> listPapers(Integer status, Integer pageNum, Integer pageSize, Integer warehouseId, String department) {
        StringBuilder sql = new StringBuilder("select * from exam_paper where deleted=0");
        List<Object> params = new ArrayList<>();
        if (warehouseId != null) { sql.append(" and warehouse_id=?"); params.add(warehouseId); }
        if (status != null) { sql.append(" and status=?"); params.add(status); }
        if (department != null && !department.trim().isEmpty()) {
            sql.append(" and (department is null or department='' or department=?)");
            params.add(department.trim());
        }
        sql.append(" order by id desc limit ?,?");
        params.add((pageNum - 1) * pageSize); params.add(pageSize);
        return jdbcTemplate.query(sql.toString(), params.toArray(), (rs,rowNum) -> mapPaper(rs));
    }

    public int countPapers(Integer status, Integer warehouseId) {
        StringBuilder sql = new StringBuilder("select count(*) from exam_paper where deleted=0");
        List<Object> params = new ArrayList<>();
        if (warehouseId != null) { sql.append(" and warehouse_id=?"); params.add(warehouseId); }
        if (status != null) { sql.append(" and status=?"); params.add(status); }
        Integer n=jdbcTemplate.queryForObject(sql.toString(), params.toArray(), Integer.class);
        return n==null?0:n;
    }

    public ExamPaper getPaperById(Integer id, Integer warehouseId) {
        String sql="select * from exam_paper where id=? and deleted=0";
        List<Object> ps=new ArrayList<>(); ps.add(id);
        if (warehouseId != null) { sql += " and warehouse_id=?"; ps.add(warehouseId); }
        List<ExamPaper> list=jdbcTemplate.query(sql, ps.toArray(), (rs,rowNum)->mapPaper(rs));
        return list.isEmpty()?null:list.get(0);
    }

    public int deletePaper(Integer id, Integer warehouseId) {
        if (warehouseId == null) return deletePaper(id);
        return jdbcTemplate.update("update exam_paper set deleted=1 where id=? and warehouse_id=?", id, warehouseId);
    }

    private ExamPaper mapPaper(java.sql.ResultSet rs) throws java.sql.SQLException {
        ExamPaper p=new ExamPaper(); p.setId(rs.getInt("id"));
        p.setWarehouseId((Integer)rs.getObject("warehouse_id")); p.setDepartment(rs.getString("department")); p.setTitle(rs.getString("title"));
        p.setDuration(rs.getInt("duration")); p.setTotalScore(rs.getInt("total_score"));
        p.setPassScore(rs.getInt("pass_score")); p.setStatus(rs.getInt("status"));
        p.setQuestionCount(rs.getInt("question_count")); p.setCreateTime(rs.getString("create_time"));
        p.setUpdateTime(rs.getString("update_time")); p.setDeleted(rs.getInt("deleted")); return p;
    }

    // ==================== 试卷题目关联 ====================

    public int addPaperQuestion(Integer paperId, Integer questionId, Integer order, Integer score) {
        String sql = "insert into exam_paper_question (paper_id, question_id, question_order, score) values (?,?,?,?)";
        return jdbcTemplate.update(sql, paperId, questionId, order, score);
    }

    public int deletePaperQuestions(Integer paperId) {
        return jdbcTemplate.update("delete from exam_paper_question where paper_id=?", paperId);
    }

    public List<Map<String, Object>> listPaperQuestions(Integer paperId) {
        String sql = "select pq.*, q.type, q.title, q.options, q.answer as correct_answer from exam_paper_question pq " +
                "left join exam_question q on pq.question_id = q.id where pq.paper_id=? order by pq.question_order";
        return jdbcTemplate.queryForList(sql, paperId);
    }

    // ==================== 用户管理 ====================

    public ExamUser login(String name, String code) {
        List<ExamUser> list = jdbcTemplate.query(
                "select * from exam_user where name=? and (code=? or (? is null and code is null))",
                new Object[]{name, code, code}, (rs, rowNum) -> {
                    ExamUser u = new ExamUser();
                    u.setId(rs.getInt("id"));
                    u.setWarehouseId((Integer) rs.getObject("warehouse_id"));
                    u.setName(rs.getString("name"));
                    u.setCode(rs.getString("code"));
                    u.setType(rs.getString("type"));
                    u.setExaminerScore((Integer) rs.getObject("examiner_score"));
                    return u;
                });
        return list.isEmpty() ? null : list.get(0);
    }

    public ExamUser adminLogin(String name, String password) {
        List<ExamUser> list = jdbcTemplate.query(
                "select * from exam_user where name=? and password=? and type='admin'",
                new Object[]{name, password}, (rs, rowNum) -> {
                    ExamUser u = new ExamUser();
                    u.setId(rs.getInt("id"));
                    u.setWarehouseId((Integer) rs.getObject("warehouse_id"));
                    u.setName(rs.getString("name"));
                    u.setCode(rs.getString("code"));
                    u.setType(rs.getString("type"));
                    u.setExaminerScore((Integer) rs.getObject("examiner_score"));
                    return u;
                });
        return list.isEmpty() ? null : list.get(0);
    }

    public ExamUser examinerLogin(String name, String password) {
        List<ExamUser> list = jdbcTemplate.query(
                "select * from exam_user where name=? and password=? and type='examiner'",
                new Object[]{name, password}, (rs, rowNum) -> {
                    ExamUser u = new ExamUser();
                    u.setId(rs.getInt("id"));
                    u.setWarehouseId((Integer) rs.getObject("warehouse_id"));
                    u.setName(rs.getString("name"));
                    u.setCode(rs.getString("code"));
                    u.setType(rs.getString("type"));
                    u.setExaminerScore((Integer) rs.getObject("examiner_score"));
                    return u;
                });
        return list.isEmpty() ? null : list.get(0);
    }

    public List<ExamUser> listExaminers() {
        return jdbcTemplate.query("select id,name,code,type,identity,warehouse_id,examiner_score,create_time from exam_user where type='examiner' order by id desc",
                (rs, rowNum) -> {
                    ExamUser u = new ExamUser();
                    u.setId(rs.getInt("id"));
                    u.setWarehouseId((Integer) rs.getObject("warehouse_id"));
                    u.setName(rs.getString("name"));
                    u.setCode(rs.getString("code"));
                    u.setType(rs.getString("type"));
                    u.setExaminerScore((Integer) rs.getObject("examiner_score"));
                    u.setCreateTime(rs.getString("create_time"));
                    return u;
                });
    }

    public int updateExaminer(Integer id, String name, String code, String password) {
        return updateExaminer(id, name, code, password, null);
    }

    public int updateExaminer(Integer id, String name, String code, String password, Integer examinerScore) {
        StringBuilder sql = new StringBuilder("update exam_user set name=?, code=?");
        List<Object> params = new ArrayList<>();
        params.add(name);
        params.add(code);
        if (password != null && !password.trim().isEmpty()) {
            sql.append(", password=?");
            params.add(password);
        }
        if (examinerScore != null) {
            sql.append(", examiner_score=?");
            params.add(Math.max(0, Math.min(10, examinerScore)));
        }
        sql.append(" where id=? and type='examiner'");
        params.add(id);
        return jdbcTemplate.update(sql.toString(), params.toArray());
    }

    public int deleteExaminer(Integer id) {
        return jdbcTemplate.update("delete from exam_user where id=? and type='examiner'", id);
    }

    public int addUser(ExamUser user) {
        Integer score = "examiner".equals(user.getType())
                ? (user.getExaminerScore() == null ? 10 : Math.max(0, Math.min(10, user.getExaminerScore())))
                : null;
        String dept = "admin".equals(user.getType()) || user.getDepartment() == null || user.getDepartment().trim().isEmpty()
                ? null : user.getDepartment().trim();
        return jdbcTemplate.update("insert into exam_user (name, code, type, password, identity, department, examiner_score, warehouse_id) values (?,?,?,?,?,?,?,?)",
                user.getName(), user.getCode(), user.getType(), user.getPassword(), user.getIdentity(), dept, score, user.getWarehouseId());
    }

    public ExamUser getUserByNameCode(String name, String code) {
        List<ExamUser> list = jdbcTemplate.query(
                "select * from exam_user where name=? and code=?",
                new Object[]{name, code}, (rs, rowNum) -> {
                    ExamUser u = new ExamUser();
                    u.setId(rs.getInt("id"));
                    u.setWarehouseId((Integer) rs.getObject("warehouse_id"));
                    u.setName(rs.getString("name"));
                    u.setCode(rs.getString("code"));
                    u.setType(rs.getString("type"));
                    u.setExaminerScore((Integer) rs.getObject("examiner_score"));
                    return u;
                });
        return list.isEmpty() ? null : list.get(0);
    }

    public List<ExamUser> listAccounts(String keyword,Integer pageNum,Integer pageSize,Integer warehouseId) {
        return listAccounts(keyword, pageNum, pageSize, warehouseId, null);
    }

    /** 账号列表；department 非空时只查该部门（不加 = 查全部）。 */
    public List<ExamUser> listAccounts(String keyword,Integer pageNum,Integer pageSize,Integer warehouseId,String department) {
        StringBuilder sql=new StringBuilder("select id,name,code,type,identity,department,examiner_score,warehouse_id,create_time from exam_user where 1=1");List<Object> ps=new ArrayList<>();
        if(warehouseId!=null){sql.append(" and (warehouse_id=? or type='admin')");ps.add(warehouseId);} if(keyword!=null&&!keyword.trim().isEmpty()){sql.append(" and (name like concat('%',?,'%') or code like concat('%',?,'%') or identity like concat('%',?,'%'))");ps.add(keyword.trim());ps.add(keyword.trim());ps.add(keyword.trim());}
        if(department!=null&&!department.trim().isEmpty()){sql.append(" and department=?");ps.add(department.trim());}
        sql.append(" order by id desc limit ?,?");ps.add((pageNum-1)*pageSize);ps.add(pageSize);
        return jdbcTemplate.query(sql.toString(),ps.toArray(),(rs,rowNum)->mapUser(rs));
    }
    public int countAccounts(String keyword,Integer warehouseId) {
        return countAccounts(keyword, warehouseId, null);
    }
    public int countAccounts(String keyword,Integer warehouseId,String department) {
        StringBuilder sql=new StringBuilder("select count(*) from exam_user where 1=1");List<Object>ps=new ArrayList<>();if(warehouseId!=null){sql.append(" and (warehouse_id=? or type='admin')");ps.add(warehouseId);}if(keyword!=null&&!keyword.trim().isEmpty()){sql.append(" and (name like concat('%',?,'%') or code like concat('%',?,'%') or identity like concat('%',?,'%'))");ps.add(keyword.trim());ps.add(keyword.trim());ps.add(keyword.trim());}
        if(department!=null&&!department.trim().isEmpty()){sql.append(" and department=?");ps.add(department.trim());}
        Integer n=jdbcTemplate.queryForObject(sql.toString(),ps.toArray(),Integer.class);return n==null?0:n;
    }
    public int updateAccount(Integer id,String name,String code,String password,String type,String identity,Integer examinerScore,Integer warehouseId) {
        return buildUpdateAccount(id, name, code, password, type, identity, null, false, examinerScore, warehouseId);
    }
    /** 带部门的账号更新：department 为空表示不限部门（只有调用方显式传部门时才走这里）。 */
    public int updateAccountWithDepartment(Integer id,String name,String code,String password,String type,String identity,String department,Integer examinerScore,Integer warehouseId) {
        return buildUpdateAccount(id, name, code, password, type, identity, department, true, examinerScore, warehouseId);
    }
    private int buildUpdateAccount(Integer id,String name,String code,String password,String type,String identity,String department,boolean withDepartment,Integer examinerScore,Integer warehouseId) {
        StringBuilder sql=new StringBuilder("update exam_user set name=?, code=?, type=?, identity=?");
        List<Object> ps=new ArrayList<>(); ps.add(name); ps.add(code); ps.add(type); ps.add(identity);
        if(password!=null&&!password.trim().isEmpty()){ sql.append(", password=?"); ps.add(password); }
        // 只有显式传了部门才更新该列，避免旧的调用方把已有部门清空
        if(withDepartment){
            if("admin".equals(type)) sql.append(", department=null");
            else { sql.append(", department=?"); ps.add(department==null||department.trim().isEmpty()?null:department.trim()); }
        }
        if("examiner".equals(type)) {
            if(examinerScore!=null){ sql.append(", examiner_score=?"); ps.add(Math.max(0,Math.min(10,examinerScore))); }
            else sql.append(", examiner_score=coalesce(examiner_score,10)");
        } else sql.append(", examiner_score=null");
        // 管理员账号为全局账号；将其改为考生/考官时写入当前仓库，反之清空仓库。
        if("admin".equals(type)) sql.append(", warehouse_id=null");
        else if(warehouseId!=null){ sql.append(", warehouse_id=?"); ps.add(warehouseId); }
        sql.append(" where id=?"); ps.add(id);
        if(warehouseId!=null){ sql.append(" and (warehouse_id=? or type='admin')"); ps.add(warehouseId); }
        return jdbcTemplate.update(sql.toString(),ps.toArray());
    }
    public int deleteAccount(Integer id,Integer warehouseId) { if(warehouseId==null)return deleteAccount(id);return jdbcTemplate.update("delete from exam_user where id=? and warehouse_id=? and type<>'admin'",id,warehouseId); }
    public int deductExaminerScore(Integer id,Integer deductScore,Integer warehouseId) { String sql="update exam_user set examiner_score=greatest(coalesce(examiner_score,10)-?,0) where id=? and type='examiner'";List<Object>ps=new ArrayList<>();ps.add(deductScore);ps.add(id);if(warehouseId!=null){sql+=" and warehouse_id=?";ps.add(warehouseId);}return jdbcTemplate.update(sql,ps.toArray()); }

    /** 仓库维度考生/考官登录；管理员账号不走此方法。 */
    public ExamUser getUserByName(String name, Integer warehouseId) {
        String sql="select * from exam_user where name=? and type='student'";
        List<Object> ps=new ArrayList<>(); ps.add(name);
        if (warehouseId != null) { sql += " and warehouse_id=?"; ps.add(warehouseId); }
        List<ExamUser> list=jdbcTemplate.query(sql, ps.toArray(), (rs,rowNum)->mapUser(rs));
        return list.isEmpty()?null:list.get(0);
    }

    public ExamUser examinerLogin(String name, String password, Integer warehouseId) {
        String sql="select * from exam_user where name=? and password=? and type='examiner'";
        List<Object> ps=new ArrayList<>(); ps.add(name); ps.add(password);
        if (warehouseId != null) { sql += " and warehouse_id=?"; ps.add(warehouseId); }
        List<ExamUser> list=jdbcTemplate.query(sql, ps.toArray(), (rs,rowNum)->mapUser(rs));
        return list.isEmpty()?null:list.get(0);
    }

    public ExamUser adminLogin(String name, String password, Integer warehouseId) {
        // 管理员账号是全局账号；warehouseId 仅作为登录上下文返回，不参与账号过滤。
        return adminLogin(name, password);
    }

    public List<ExamUser> listExaminers(Integer warehouseId) {
        String sql="select id,name,code,type,identity,warehouse_id,examiner_score,create_time from exam_user where type='examiner'";
        List<Object> ps=new ArrayList<>();
        if (warehouseId != null) { sql += " and warehouse_id=?"; ps.add(warehouseId); }
        sql += " order by id desc";
        return jdbcTemplate.query(sql, ps.toArray(), (rs,rowNum)->mapUser(rs));
    }

    public int updateExaminer(Integer id, String name, String code, String password, Integer examinerScore, Integer warehouseId) {
        StringBuilder sql=new StringBuilder("update exam_user set name=?, code=?"); List<Object> ps=new ArrayList<>(); ps.add(name); ps.add(code);
        if (password!=null && !password.trim().isEmpty()) { sql.append(", password=?"); ps.add(password); }
        if (examinerScore!=null) { sql.append(", examiner_score=?"); ps.add(Math.max(0,Math.min(10,examinerScore))); }
        sql.append(" where id=? and type='examiner'"); ps.add(id);
        if (warehouseId!=null) { sql.append(" and warehouse_id=?"); ps.add(warehouseId); }
        return jdbcTemplate.update(sql.toString(), ps.toArray());
    }

    public int deleteExaminer(Integer id, Integer warehouseId) {
        if (warehouseId==null) return deleteExaminer(id);
        return jdbcTemplate.update("delete from exam_user where id=? and type='examiner' and warehouse_id=?",id,warehouseId);
    }

    public ExamUser getUserById(Integer id, Integer warehouseId) {
        String sql="select * from exam_user where id=?"; List<Object> ps=new ArrayList<>(); ps.add(id);
        if (warehouseId!=null) { sql += " and warehouse_id=?"; ps.add(warehouseId); }
        List<ExamUser> list=jdbcTemplate.query(sql, ps.toArray(), (rs,rowNum)->mapUser(rs));
        return list.isEmpty()?null:list.get(0);
    }

    private ExamUser mapUser(java.sql.ResultSet rs) throws java.sql.SQLException {
        ExamUser u=new ExamUser(); u.setId(rs.getInt("id")); u.setWarehouseId((Integer)rs.getObject("warehouse_id"));
        u.setName(rs.getString("name")); u.setCode(rs.getString("code")); u.setType(rs.getString("type"));
        // 永不把明文密码映射到响应对象（登录校验由 SQL 完成）。
        u.setIdentity(rs.getString("identity"));
        try { u.setDepartment(rs.getString("department")); } catch (java.sql.SQLException ignore) { /* 未执行部门迁移脚本 */ }
        u.setExaminerScore((Integer)rs.getObject("examiner_score")); u.setCreateTime(rs.getString("create_time")); return u;
    }

    public List<ExamWarehouse> listWarehouses() {
        return jdbcTemplate.query("select id,code,name,enabled,sort_order as sort from exam_warehouse where enabled=1 order by sort_order,id",
                (rs,rowNum)->{ ExamWarehouse w=new ExamWarehouse(); w.setId(rs.getInt("id")); w.setCode(rs.getString("code")); w.setName(rs.getString("name")); w.setEnabled(rs.getInt("enabled")); w.setSort(rs.getInt("sort")); return w; });
    }

    // ==================== 考试记录 ====================

    public int addRecord(ExamRecord r) {
        String sql = "insert into exam_record (paper_id, paper_title, user_id, user_name, user_code, status, start_time, warehouse_id) values (?,?,?,?,?,?,?,?)";
        return jdbcTemplate.update(sql, r.getPaperId(), r.getPaperTitle(), r.getUserId(), r.getUserName(), r.getUserCode(), r.getStatus(), r.getStartTime(), r.getWarehouseId());
    }

    public Integer addRecordAndGetId(ExamRecord r) {
        String sql = "insert into exam_record (paper_id, paper_title, user_id, user_name, user_code, status, start_time, warehouse_id) values (?,?,?,?,?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            java.sql.PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setObject(1, r.getPaperId());
            ps.setString(2, r.getPaperTitle());
            ps.setObject(3, r.getUserId());
            ps.setString(4, r.getUserName());
            ps.setString(5, r.getUserCode());
            ps.setString(6, r.getStatus());
            ps.setString(7, r.getStartTime());
            ps.setObject(8, r.getWarehouseId());
            return ps;
        }, keyHolder);
        return keyHolder.getKey() == null ? null : keyHolder.getKey().intValue();
    }

    public Integer getLastRecordId() {
        return jdbcTemplate.queryForObject("select last_insert_id()", Integer.class);
    }

    public Integer getRecordIdByUserAndPaper(Integer paperId, Integer userId, String userName, String userCode) {
        String sql = "select id from exam_record where paper_id=? and " +
                (userId != null ? "user_id=?" : "user_name=? and coalesce(user_code,'')=?") +
                " order by id desc limit 1";
        List<Object> params = new ArrayList<>();
        params.add(paperId);
        if (userId != null) {
            params.add(userId);
        } else {
            params.add(userName);
            params.add(userCode == null ? "" : userCode);
        }
        List<Integer> ids = jdbcTemplate.query(sql, params.toArray(), (rs, rowNum) -> rs.getInt("id"));
        return ids.isEmpty() ? null : ids.get(0);
    }

    public ExamRecord getUserPaperRecord(Integer paperId, Integer userId, String userName, String userCode) {
        String sql = "select * from exam_record where paper_id=? and " +
                (userId != null ? "user_id=?" : "user_name=? and coalesce(user_code,'')=?") +
                " order by id desc limit 1";
        List<Object> params = new ArrayList<>();
        params.add(paperId);
        if (userId != null) {
            params.add(userId);
        } else {
            params.add(userName);
            params.add(userCode == null ? "" : userCode);
        }
        List<ExamRecord> list = jdbcTemplate.query(sql, params.toArray(), (rs, rowNum) -> {
            ExamRecord r = new ExamRecord();
            r.setId(rs.getInt("id"));
            r.setWarehouseId((Integer) rs.getObject("warehouse_id"));
            r.setPaperId(rs.getInt("paper_id"));
            r.setStatus(rs.getString("status"));
            r.setStartTime(rs.getString("start_time"));
            r.setUserName(rs.getString("user_name"));
            return r;
        });
        return list.isEmpty() ? null : list.get(0);
    }

    /** 按仓库查询或恢复考试记录；warehouseId 为空时保留旧版全局行为。 */
    public ExamRecord getUserPaperRecord(Integer paperId, Integer userId, String userName, String userCode, Integer warehouseId) {
        String sql = "select * from exam_record where paper_id=? and " +
                (userId != null ? "user_id=?" : "user_name=? and coalesce(user_code,'')=?");
        List<Object> ps=new ArrayList<>(); ps.add(paperId);
        if (userId != null) ps.add(userId); else { ps.add(userName); ps.add(userCode==null?"":userCode); }
        if (warehouseId != null) { sql += " and warehouse_id=?"; ps.add(warehouseId); }
        sql += " order by id desc limit 1";
        List<ExamRecord> list=jdbcTemplate.query(sql, ps.toArray(), (rs,rowNum)->mapRecord(rs));
        return list.isEmpty()?null:list.get(0);
    }

    public Integer getRecordIdByUserAndPaper(Integer paperId, Integer userId, String userName, String userCode, Integer warehouseId) {
        ExamRecord r=getUserPaperRecord(paperId,userId,userName,userCode,warehouseId); return r==null?null:r.getId();
    }

    /** 兼容 JDBC 对同一数值列可能返回 Integer / Long / BigDecimal 等不同包装类型的情况。 */
    private Integer toInt(Object value) {
        if (value == null) return 0;
        return value instanceof Number ? ((Number) value).intValue() : Integer.valueOf(value.toString().trim());
    }

    private ExamRecord mapRecord(java.sql.ResultSet rs) throws java.sql.SQLException {
        ExamRecord r=new ExamRecord(); r.setId(rs.getInt("id")); r.setWarehouseId((Integer)rs.getObject("warehouse_id"));
        r.setPaperId(rs.getInt("paper_id")); r.setPaperTitle(rs.getString("paper_title"));
        r.setUserId((Integer)rs.getObject("user_id")); r.setUserName(rs.getString("user_name")); r.setUserCode(rs.getString("user_code"));
        r.setExaminerId((Integer)rs.getObject("examiner_id")); r.setExaminerName(rs.getString("examiner_name"));
        r.setScore((Integer)rs.getObject("score"));
        try { r.setTheoryScore((Integer) rs.getObject("theory_score")); } catch (java.sql.SQLException ignored) { }
        try { r.setPracticalScore((Integer) rs.getObject("practical_score")); } catch (java.sql.SQLException ignored) { }
        try { r.setFinalScore((Integer) rs.getObject("final_score")); } catch (java.sql.SQLException ignored) { r.setFinalScore(r.getScore()); }
        // 优先使用 recordScoreSelect() 的实时计算列 essay_graded_calc；
        // 若当前查询未带该列，再回退到 exam_record.essay_graded 物理列。
        // 注意：MySQL 会把 CASE 表达式（含整数字面量）的类型解析为 BIGINT，
        // JDBC 返回的是 Long 而非 Integer，因此必须按 Number 转换，不能直接强转 Integer。
        try {
            r.setEssayGraded(toInt(rs.getObject("essay_graded_calc")));
        } catch (java.sql.SQLException noCalcColumn) {
            try { r.setEssayGraded(toInt(rs.getObject("essay_graded"))); } catch (java.sql.SQLException ignored) { r.setEssayGraded(0); }
        }
        try { r.setPassScore((Integer)rs.getObject("pass_score")); } catch (java.sql.SQLException ignored) { }
        try { r.setCertificateEligible((Integer)rs.getObject("certificate_eligible")); } catch (java.sql.SQLException ignored) { r.setCertificateEligible(0); }
        r.setStatus(rs.getString("status"));
        r.setStartTime(rs.getString("start_time")); r.setEndTime(rs.getString("end_time"));
        r.setDurationUsed((Integer)rs.getObject("duration_used")); r.setCreateTime(rs.getString("create_time")); return r;
    }

    public int completeRecord(Integer recordId, Integer score, String endTime, Integer durationUsed) {
        return jdbcTemplate.update(
                "update exam_record set score=?, end_time=?, duration_used=?, status='completed' " +
                        "where id=? and status='in_progress'",
                score, endTime, durationUsed, recordId);
    }

    public int updateRecordScore(Integer recordId, Integer score, String endTime, Integer durationUsed) {
        StringBuilder sql = new StringBuilder("update exam_record set ");
        List<Object> params = new ArrayList<>();
        boolean hasSet = false;
        if (score != null) {
            sql.append("score=?");
            params.add(score);
            hasSet = true;
        }
        if (endTime != null) {
            if (hasSet) sql.append(", ");
            sql.append("end_time=?");
            params.add(endTime);
            hasSet = true;
        }
        if (durationUsed != null) {
            if (hasSet) sql.append(", ");
            sql.append("duration_used=?");
            params.add(durationUsed);
            hasSet = true;
        }
        if (!hasSet) return 0;
        sql.append(" where id=?");
        params.add(recordId);
        return jdbcTemplate.update(sql.toString(), params.toArray());
    }

    public List<ExamRecord> listRecords(Integer paperId, String userName, Integer pageNum, Integer pageSize) {
        StringBuilder sql = new StringBuilder("select * from exam_record where 1=1");
        List<Object> params = new ArrayList<>();
        if (paperId != null) {
            sql.append(" and paper_id=?");
            params.add(paperId);
        }
        if (userName != null && !userName.isEmpty()) {
            sql.append(" and user_name like concat('%',?,'%')");
            params.add(userName);
        }
        sql.append(" order by id desc limit ?,?");
        params.add((pageNum - 1) * pageSize);
        params.add(pageSize);
        return jdbcTemplate.query(sql.toString(), params.toArray(), (rs, rowNum) -> {
            ExamRecord r = new ExamRecord();
            r.setId(rs.getInt("id"));
            r.setWarehouseId((Integer) rs.getObject("warehouse_id"));
            r.setPaperId(rs.getInt("paper_id"));
            r.setPaperTitle(rs.getString("paper_title"));
            r.setUserName(rs.getString("user_name"));
            r.setUserCode(rs.getString("user_code"));
            r.setExaminerId((Integer) rs.getObject("examiner_id"));
            r.setExaminerName(rs.getString("examiner_name"));
            r.setScore(rs.getInt("score"));
            r.setStatus(rs.getString("status"));
            r.setStartTime(rs.getString("start_time"));
            r.setEndTime(rs.getString("end_time"));
            r.setDurationUsed(rs.getInt("duration_used"));
            r.setCreateTime(rs.getString("create_time"));
            return r;
        });
    }

    public int countRecords(Integer paperId, String userName) {
        StringBuilder sql = new StringBuilder("select count(*) from exam_record where 1=1");
        List<Object> params = new ArrayList<>();
        if (paperId != null) {
            sql.append(" and paper_id=?");
            params.add(paperId);
        }
        if (userName != null && !userName.isEmpty()) {
            sql.append(" and user_name like concat('%',?,'%')");
            params.add(userName);
        }
        return jdbcTemplate.queryForObject(sql.toString(), params.toArray(), Integer.class);
    }

    public ExamRecord getRecordById(Integer id) {
        List<ExamRecord> list = jdbcTemplate.query(
                "select r.*, p.pass_score from exam_record r left join exam_paper p on p.id=r.paper_id where r.id=?",
                new Object[]{id}, (rs, rowNum) -> {
                    ExamRecord r = new ExamRecord();
                    r.setId(rs.getInt("id"));
                    r.setWarehouseId((Integer) rs.getObject("warehouse_id"));
                    r.setPaperId(rs.getInt("paper_id"));
                    r.setPaperTitle(rs.getString("paper_title"));
                    r.setUserId(rs.getInt("user_id"));
                    r.setUserName(rs.getString("user_name"));
                    r.setUserCode(rs.getString("user_code"));
                    r.setExaminerId((Integer) rs.getObject("examiner_id"));
                    r.setExaminerName(rs.getString("examiner_name"));
                    r.setScore(rs.getInt("score"));
                    r.setPassScore(rs.getInt("pass_score"));
                    r.setStatus(rs.getString("status"));
                    r.setStartTime(rs.getString("start_time"));
                    r.setEndTime(rs.getString("end_time"));
                    r.setDurationUsed(rs.getInt("duration_used"));
                    return r;
                });
        return list.isEmpty() ? null : list.get(0);
    }

    public List<ExamRecord> getUserRecords(Integer userId, String userName) {
        String sql;
        Object[] params;
        if (userId != null) {
            sql = "select * from exam_record where user_id=? order by id desc";
            params = new Object[]{userId};
        } else {
            sql = "select * from exam_record where user_name=? order by id desc";
            params = new Object[]{userName};
        }
        return jdbcTemplate.query(sql, params, (rs, rowNum) -> {
            ExamRecord r = new ExamRecord();
            r.setId(rs.getInt("id"));
            r.setWarehouseId((Integer) rs.getObject("warehouse_id"));
            r.setPaperId(rs.getInt("paper_id"));
            r.setPaperTitle(rs.getString("paper_title"));
            r.setScore(rs.getInt("score"));
            r.setStartTime(rs.getString("start_time"));
            r.setEndTime(rs.getString("end_time"));
            r.setDurationUsed(rs.getInt("duration_used"));
            r.setCreateTime(rs.getString("create_time"));
            return r;
        });
    }

    /** 记录查询公共列：r.* 已含 exam_record.essay_graded 物理列，故计算列改用 essay_graded_calc 别名，避免同名列冲突。 */
    private String recordScoreSelect() {
        return "r.*, p.pass_score, "
                + "case when not exists (select 1 from exam_answer ea join exam_question eq on eq.id=ea.question_id "
                + "where ea.record_id=r.id and eq.type='essay' and ea.is_correct is null) then 1 else 0 end as essay_graded_calc";
    }

    public List<ExamRecord> listRecords(Integer paperId, String userName, Integer pageNum, Integer pageSize, Integer warehouseId) {
        StringBuilder sql=new StringBuilder("select ").append(recordScoreSelect()).append(" from exam_record r left join exam_paper p on p.id=r.paper_id where 1=1"); List<Object> ps=new ArrayList<>();
        if (warehouseId!=null) { sql.append(" and r.warehouse_id=?"); ps.add(warehouseId); }
        if (paperId!=null) { sql.append(" and r.paper_id=?"); ps.add(paperId); }
        if (userName!=null && !userName.isEmpty()) { sql.append(" and r.user_name like concat('%',?,'%')"); ps.add(userName); }
        sql.append(" order by r.id desc limit ?,?"); ps.add((pageNum-1)*pageSize); ps.add(pageSize);
        return jdbcTemplate.query(sql.toString(),ps.toArray(),(rs,rowNum)->mapRecord(rs));
    }

    public int countRecords(Integer paperId, String userName, Integer warehouseId) {
        StringBuilder sql=new StringBuilder("select count(*) from exam_record where 1=1"); List<Object> ps=new ArrayList<>();
        if (warehouseId!=null) { sql.append(" and warehouse_id=?"); ps.add(warehouseId); }
        if (paperId!=null) { sql.append(" and paper_id=?"); ps.add(paperId); }
        if (userName!=null && !userName.isEmpty()) { sql.append(" and user_name like concat('%',?,'%')"); ps.add(userName); }
        Integer n=jdbcTemplate.queryForObject(sql.toString(),ps.toArray(),Integer.class); return n==null?0:n;
    }

    /** 删除成绩记录及其答案、实操明细；证书记录保留，避免影响历史证书核验。 */
    @Transactional
    public int deleteRecord(Integer recordId, Integer warehouseId) {
        if (recordId == null || getRecordById(recordId, warehouseId) == null) return 0;
        jdbcTemplate.update("delete from exam_answer where record_id=?", recordId);
        jdbcTemplate.update("delete from exam_practical where record_id=?", recordId);
        String sql = "delete from exam_record where id=?";
        List<Object> ps = new ArrayList<>(); ps.add(recordId);
        if (warehouseId != null) { sql += " and warehouse_id=?"; ps.add(warehouseId); }
        return jdbcTemplate.update(sql, ps.toArray());
    }

    public ExamRecord getRecordById(Integer id, Integer warehouseId) {
        String sql="select "+recordScoreSelect()+" from exam_record r left join exam_paper p on p.id=r.paper_id where r.id=?";
        List<Object> ps=new ArrayList<>(); ps.add(id);
        if (warehouseId!=null) { sql += " and r.warehouse_id=?"; ps.add(warehouseId); }
        List<ExamRecord> list=jdbcTemplate.query(sql,ps.toArray(),(rs,rowNum)->{ ExamRecord r=mapRecord(rs); r.setPassScore((Integer)rs.getObject("pass_score")); return r; });
        return list.isEmpty()?null:list.get(0);
    }

    public List<ExamRecord> getUserRecords(Integer userId, String userName, Integer warehouseId) {
        String sql="select "+recordScoreSelect()+" from exam_record r left join exam_paper p on p.id=r.paper_id where "+(userId!=null?"r.user_id=?":"r.user_name=?"); List<Object> ps=new ArrayList<>(); ps.add(userId!=null?userId:userName);
        if (warehouseId!=null) { sql += " and r.warehouse_id=?"; ps.add(warehouseId); }
        sql += " order by r.id desc";
        return jdbcTemplate.query(sql,ps.toArray(),(rs,rowNum)->mapRecord(rs));
    }

    public int completeRecord(Integer recordId,Integer score,String endTime,Integer durationUsed,Integer warehouseId) {
        String sql="update exam_record set score=?, end_time=?, duration_used=?, status='completed' where id=? and status='in_progress'";
        List<Object> ps=new ArrayList<>(); ps.add(score); ps.add(endTime); ps.add(durationUsed); ps.add(recordId);
        if (warehouseId!=null) { sql += " and warehouse_id=?"; ps.add(warehouseId); }
        return jdbcTemplate.update(sql,ps.toArray());
    }

    /**
     * 交卷抢占：只有 in_progress 的记录能改成 submitting。
     * 返回 0 表示已有一次交卷正在进行或已完成，直接拒绝，防止答案被写入两遍。
     */
    public int claimSubmit(Integer recordId, Integer warehouseId) {
        String sql = "update exam_record set status='submitting' where id=? and status='in_progress'";
        List<Object> ps = new ArrayList<>(); ps.add(recordId);
        if (warehouseId != null) { sql += " and warehouse_id=?"; ps.add(warehouseId); }
        return jdbcTemplate.update(sql, ps.toArray());
    }

    /** 交卷过程出错时释放抢占，把状态放回 in_progress，允许考生重新交卷。 */
    public int releaseSubmit(Integer recordId, Integer warehouseId) {
        String sql = "update exam_record set status='in_progress' where id=? and status='submitting'";
        List<Object> ps = new ArrayList<>(); ps.add(recordId);
        if (warehouseId != null) { sql += " and warehouse_id=?"; ps.add(warehouseId); }
        return jdbcTemplate.update(sql, ps.toArray());
    }

    public int updateRecordScore(Integer recordId,Integer score,String endTime,Integer durationUsed,Integer warehouseId) {
        StringBuilder sql=new StringBuilder("update exam_record set "); List<Object> ps=new ArrayList<>(); boolean has=false;
        if(score!=null){sql.append("score=?");ps.add(score);has=true;} if(endTime!=null){if(has)sql.append(", ");sql.append("end_time=?");ps.add(endTime);has=true;} if(durationUsed!=null){if(has)sql.append(", ");sql.append("duration_used=?");ps.add(durationUsed);has=true;} if(!has)return 0;
        sql.append(" where id=?");ps.add(recordId); if(warehouseId!=null){sql.append(" and warehouse_id=?");ps.add(warehouseId);} return jdbcTemplate.update(sql.toString(),ps.toArray());
    }

    /** 计算并保存理论分、实操分和最终加权分。最终分按理论40%、实操60%四舍五入。 */
    public ExamRecord recalculateRecordScores(Integer recordId, Integer warehouseId) {
        ExamRecord record = getRecordById(recordId, warehouseId);
        if (record == null) return null;
        Integer theory = jdbcTemplate.queryForObject(
                "select coalesce(sum(score),0) from exam_answer where record_id=? and question_type<>'practical'",
                new Object[]{recordId}, Integer.class);
        Integer practical = record.getPracticalScore();
        if (practical == null) practical = 0;
        Integer finalScore = (int) Math.round((theory == null ? 0 : theory) * 0.4 + practical * 0.6);
        jdbcTemplate.update("update exam_record set theory_score=?, practical_score=?, final_score=?, score=? where id=?"
                        + (warehouseId == null ? "" : " and warehouse_id=?"),
                warehouseId == null
                        ? new Object[]{theory == null ? 0 : theory, practical, finalScore, finalScore, recordId}
                        : new Object[]{theory == null ? 0 : theory, practical, finalScore, finalScore, recordId, warehouseId});
        record.setTheoryScore(theory == null ? 0 : theory);
        record.setPracticalScore(practical);
        record.setFinalScore(finalScore);
        record.setScore(finalScore);
        return record;
    }

    /** 录入线下实操分（0~100），并立即刷新最终加权分。 */
    public int updateRecordPracticalScore(Integer recordId, Integer practicalScore, Integer warehouseId) {
        String sql = "update exam_record set practical_score=? where id=?";
        List<Object> ps = new ArrayList<>(); ps.add(practicalScore); ps.add(recordId);
        if (warehouseId != null) { sql += " and warehouse_id=?"; ps.add(warehouseId); }
        int rows = jdbcTemplate.update(sql, ps.toArray());
        if (rows > 0) recalculateRecordScores(recordId, warehouseId);
        return rows;
    }

    public int sumPracticalScore(Integer recordId) {
        Integer sum = jdbcTemplate.queryForObject("select coalesce(sum(score),0) from exam_practical where record_id=?", new Object[]{recordId}, Integer.class);
        return sum == null ? 0 : sum;
    }

    /** 后台下发证书资格：仅允许已完成且达到通过分数的考试记录。 */
    public int qualifyCertificate(Integer recordId, Integer warehouseId) {
        String sql = "update exam_record r join exam_paper p on p.id=r.paper_id "
                + "set r.certificate_eligible=1 "
                + "where r.id=? and r.status='completed' "
                + "and r.score >= coalesce(p.pass_score,60)";
        List<Object> params = new ArrayList<>();
        params.add(recordId);
        if (warehouseId != null) {
            sql += " and r.warehouse_id=?";
            params.add(warehouseId);
        }
        return jdbcTemplate.update(sql, params.toArray());
    }

    public boolean isQuestionInPaper(Integer paperId, Integer questionId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from exam_paper_question where paper_id=? and question_id=?",
                new Object[]{paperId, questionId}, Integer.class);
        return count != null && count > 0;
    }

    public List<ExamPractical> listPracticalByRecord(Integer recordId) {
        String sql = "select ep.*, q.title as question_title, q.score as question_score, " +
                "e.name as examiner_name " +
                "from exam_practical ep left join exam_question q on q.id=ep.question_id " +
                "left join exam_user e on e.id=ep.examiner_id " +
                "where ep.record_id=? order by ep.id";
        return jdbcTemplate.query(sql, new Object[]{recordId}, (rs, rowNum) -> {
            ExamPractical p = new ExamPractical();
            p.setId(rs.getInt("id"));
            p.setRecordId(rs.getInt("record_id"));
            p.setQuestionId(rs.getInt("question_id"));
            p.setExaminerId((Integer) rs.getObject("examiner_id"));
            p.setExaminerName(rs.getString("examiner_name"));
            p.setScore(rs.getInt("score"));
            p.setStatus(rs.getString("status"));
            p.setPhotos(rs.getString("photos"));
            p.setRemark(rs.getString("remark"));
            p.setCompletedAt(rs.getString("completed_at"));
            p.setQuestionTitle(rs.getString("question_title"));
            p.setQuestionScore(rs.getInt("question_score"));
            return p;
        });
    }

    public int initPracticalForRecord(Integer recordId, Integer paperId) {
        return jdbcTemplate.update(
                "insert ignore into exam_practical (record_id, question_id, score, status) " +
                        "select ?, question_id, 0, 'pending' from exam_paper_question pq " +
                        "join exam_question q on q.id=pq.question_id " +
                        "where pq.paper_id=? and q.type='practical'",
                recordId, paperId);
    }

    public int completePractical(Integer id, Integer examinerId, Integer score, String photos, String remark) {
        return jdbcTemplate.update(
                "update exam_practical set examiner_id=?, score=?, status='completed', photos=?, remark=?, completed_at=? where id=?",
                examinerId, score, photos, remark, LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), id);
    }

    public int assignExaminerToRecord(Integer practicalId, Integer examinerId) {
        return jdbcTemplate.update(
                "update exam_record r join exam_practical p on p.record_id=r.id " +
                        "join exam_user u on u.id=? set r.examiner_id=?, r.examiner_name=u.name where p.id=?",
                examinerId, examinerId, practicalId);
    }

    public int updatePracticalScore(Integer id, Integer score) {
        return jdbcTemplate.update("update exam_practical set score=? where id=?", score, id);
    }

    public ExamPractical getPracticalById(Integer id) {
        List<ExamPractical> list = jdbcTemplate.query(
                "select ep.*, q.title as question_title, q.score as question_score, e.name as examiner_name " +
                        "from exam_practical ep left join exam_question q on q.id=ep.question_id " +
                        "left join exam_user e on e.id=ep.examiner_id where ep.id=?",
                new Object[]{id}, (rs, rowNum) -> {
                    ExamPractical p = new ExamPractical();
                    p.setId(rs.getInt("id"));
                    p.setRecordId(rs.getInt("record_id"));
                    p.setQuestionId(rs.getInt("question_id"));
                    p.setExaminerId((Integer) rs.getObject("examiner_id"));
                    p.setExaminerName(rs.getString("examiner_name"));
                    p.setScore(rs.getInt("score"));
                    p.setStatus(rs.getString("status"));
                    p.setPhotos(rs.getString("photos"));
                    p.setRemark(rs.getString("remark"));
                    p.setCompletedAt(rs.getString("completed_at"));
                    p.setQuestionTitle(rs.getString("question_title"));
                    p.setQuestionScore(rs.getInt("question_score"));
                    return p;
                });
        return list.isEmpty() ? null : list.get(0);
    }

    public List<ExamRecord> listExaminerRecords(Integer paperId) {
        return listRecords(paperId, null, 1, 1000);
    }

    public List<ExamPaper> listPublishedPapers() {
        return listPapers(1, 1, 1000);
    }

    public List<ExamRecord> listExaminerRecords(Integer paperId, Integer warehouseId) { return listRecords(paperId,null,1,1000,warehouseId); }
    public List<ExamPaper> listPublishedPapers(Integer warehouseId) { return listPapers(1,1,1000,warehouseId); }

    public List<ExamPractical> listPracticalByRecord(Integer recordId, Integer warehouseId) {
        if (warehouseId != null && getRecordById(recordId,warehouseId)==null) return new ArrayList<>();
        return listPracticalByRecord(recordId);
    }

    public int initPracticalForRecord(Integer recordId,Integer paperId,Integer warehouseId) {
        if (warehouseId != null && getPaperById(paperId,warehouseId)==null) return 0;
        return initPracticalForRecord(recordId,paperId);
    }

    public int completePractical(Integer id,Integer examinerId,Integer score,String photos,String remark,Integer warehouseId) {
        String sql="update exam_practical ep join exam_record r on r.id=ep.record_id set ep.examiner_id=?, ep.score=?, ep.status='completed', ep.photos=?, ep.remark=?, ep.completed_at=? where ep.id=?";
        List<Object> ps=new ArrayList<>(); ps.add(examinerId);ps.add(score);ps.add(photos);ps.add(remark);ps.add(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));ps.add(id); if(warehouseId!=null){sql+=" and r.warehouse_id=?";ps.add(warehouseId);} return jdbcTemplate.update(sql,ps.toArray());
    }

    public int assignExaminerToRecord(Integer practicalId,Integer examinerId,Integer warehouseId) {
        String sql="update exam_record r join exam_practical p on p.record_id=r.id join exam_user u on u.id=? set r.examiner_id=?, r.examiner_name=u.name where p.id=?"; List<Object> ps=new ArrayList<>();ps.add(examinerId);ps.add(examinerId);ps.add(practicalId);if(warehouseId!=null){sql+=" and r.warehouse_id=? and u.warehouse_id=?";ps.add(warehouseId);ps.add(warehouseId);}return jdbcTemplate.update(sql,ps.toArray());
    }

    public ExamPractical getPracticalById(Integer id,Integer warehouseId) {
        ExamPractical p=getPracticalById(id); if(p==null||warehouseId==null)return p; ExamRecord r=getRecordById(p.getRecordId(),warehouseId); return r==null?null:p;
    }
    public int updatePracticalScore(Integer id,Integer score,Integer warehouseId) {
        if(warehouseId!=null && getPracticalById(id,warehouseId)==null)return 0; return updatePracticalScore(id,score);
    }

    // ==================== 答案管理 ====================

    public int addAnswer(ExamAnswer a) {
        String sql = "insert into exam_answer (record_id, question_id, question_type, user_answer, correct_answer, is_correct, score) values (?,?,?,?,?,?,?)";
        return jdbcTemplate.update(sql, a.getRecordId(), a.getQuestionId(), a.getQuestionType(), a.getUserAnswer(), a.getCorrectAnswer(), a.getIsCorrect(), a.getScore());
    }

    /** 批量写入交卷答案，避免逐条 insert 造成的多次数据库往返。 */
    public int[] batchAddAnswers(List<ExamAnswer> answers) {
        if (answers == null || answers.isEmpty()) return new int[0];
        List<Object[]> batch = new ArrayList<>(answers.size());
        for (ExamAnswer a : answers) {
            batch.add(new Object[]{
                    a.getRecordId(), a.getQuestionId(), a.getQuestionType(),
                    a.getUserAnswer(), a.getCorrectAnswer(), a.getIsCorrect(), a.getScore()
            });
        }
        return jdbcTemplate.batchUpdate(
                "insert into exam_answer (record_id, question_id, question_type, user_answer, correct_answer, is_correct, score) values (?,?,?,?,?,?,?)",
                batch);
    }

    /** 交卷落库前清空该记录已有的全部答案，保证重复提交不会让答案叠加。 */
    public int deleteAnswersByRecord(Integer recordId) {
        return jdbcTemplate.update("delete from exam_answer where record_id=?", recordId);
    }

    /** 交卷落库：清空旧答案 + 批量插入 + 完结记录，整体放在同一个事务里。 */
    @Transactional
    public int saveSubmittedAnswers(Integer recordId, List<ExamAnswer> answers, int totalScore,
                                    String endTime, Integer durationUsed, Integer warehouseId) {
        deleteAnswersByRecord(recordId);
        batchAddAnswers(answers);
        String sql = "update exam_record set score=?, end_time=?, duration_used=?, status='completed' where id=?";
        List<Object> ps = new ArrayList<>();
        ps.add(totalScore); ps.add(endTime); ps.add(durationUsed); ps.add(recordId);
        if (warehouseId != null) { sql += " and warehouse_id=?"; ps.add(warehouseId); }
        return jdbcTemplate.update(sql, ps.toArray());
    }

    /** 一次性取整张试卷的题目（含标准答案与分值），交卷时不再逐题查库。 */
    public Map<Integer, ExamQuestion> getPaperQuestionMap(Integer paperId) {
        Map<Integer, ExamQuestion> map = new LinkedHashMap<>();
        if (paperId == null) return map;
        List<ExamQuestion> list = jdbcTemplate.query(
                "select q.* from exam_paper_question pq join exam_question q on q.id=pq.question_id "
                        + "where pq.paper_id=? and q.deleted=0",
                new Object[]{paperId},
                (rs, rowNum) -> {
                    ExamQuestion q = new ExamQuestion();
                    q.setId(rs.getInt("id"));
                    q.setType(rs.getString("type"));
                    q.setTitle(rs.getString("title"));
                    q.setOptions(rs.getString("options"));
                    q.setAnswer(rs.getString("answer"));
                    q.setScore(rs.getInt("score"));
                    q.setCategory(rs.getString("category"));
                    return q;
                });
        for (ExamQuestion q : list) map.put(q.getId(), q);
        return map;
    }

    public List<Map<String, Object>> listAnswersByRecord(Integer recordId) {
        String sql = "select a.*, q.title, q.type from exam_answer a left join exam_question q on a.question_id = q.id " +
                "where a.record_id=? and (q.type is null or q.type <> 'practical')";
        return jdbcTemplate.queryForList(sql, recordId);
    }

    public int updateAnswerScore(Integer answerId, Integer score) {
        String sql = "update exam_answer set score=?, is_correct=? where id=?";
        return jdbcTemplate.update(sql, score, score != null && score > 0 ? 1 : 0, answerId);
    }

    public Map<String, Object> getAnswerByIdAndRecord(Integer answerId, Integer recordId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select a.*, q.type, q.score as question_score from exam_answer a " +
                        "left join exam_question q on q.id=a.question_id " +
                        "where a.id=? and a.record_id=?",
                answerId, recordId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public int sumRecordScore(Integer recordId) {
        Integer sum = jdbcTemplate.queryForObject(
                "select coalesce(sum(score),0) from exam_answer where record_id=?",
                new Object[]{recordId}, Integer.class);
        return sum == null ? 0 : sum;
    }

    public int sumAllRecordScore(Integer recordId) {
        Integer answerSum = jdbcTemplate.queryForObject(
                "select coalesce(sum(score),0) from exam_answer where record_id=?",
                new Object[]{recordId}, Integer.class);
        Integer practicalSum = jdbcTemplate.queryForObject(
                "select coalesce(sum(score),0) from exam_practical where record_id=?",
                new Object[]{recordId}, Integer.class);
        return (answerSum == null ? 0 : answerSum) + (practicalSum == null ? 0 : practicalSum);
    }

    public int deletePracticalAnswers(Integer recordId) {
        return jdbcTemplate.update(
                "delete a from exam_answer a join exam_question q on q.id=a.question_id " +
                        "where a.record_id=? and q.type='practical'",
                recordId);
    }

    // ==================== 账号管理（原考官账号 -> 账号管理） ====================

    public ExamUser getUserByName(String name) {
        List<ExamUser> list = jdbcTemplate.query(
                "select * from exam_user where name=?",
                new Object[]{name}, (rs, rowNum) -> {
                    ExamUser u = new ExamUser();
                    u.setId(rs.getInt("id"));
                    u.setWarehouseId((Integer) rs.getObject("warehouse_id"));
                    u.setName(rs.getString("name"));
                    u.setCode(rs.getString("code"));
                    u.setType(rs.getString("type"));
                    u.setIdentity(rs.getString("identity"));
                    u.setExaminerScore((Integer) rs.getObject("examiner_score"));
                    return u;
                });
        return list.isEmpty() ? null : list.get(0);
    }

    public List<ExamUser> listAccounts(String keyword, Integer pageNum, Integer pageSize) {
        StringBuilder sql = new StringBuilder("select id,name,code,type,identity,examiner_score,warehouse_id,create_time from exam_user where 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" and (name like concat('%',?,'%') or code like concat('%',?,'%') or identity like concat('%',?,'%'))");
            params.add(keyword.trim());
            params.add(keyword.trim());
            params.add(keyword.trim());
        }
        sql.append(" order by id desc limit ?,?");
        params.add((pageNum - 1) * pageSize);
        params.add(pageSize);
        return jdbcTemplate.query(sql.toString(), params.toArray(), (rs, rowNum) -> {
            ExamUser u = new ExamUser();
            u.setId(rs.getInt("id"));
            u.setName(rs.getString("name"));
            u.setCode(rs.getString("code"));
            u.setType(rs.getString("type"));
            u.setIdentity(rs.getString("identity"));
            u.setExaminerScore((Integer) rs.getObject("examiner_score"));
            u.setCreateTime(rs.getString("create_time"));
            return u;
        });
    }

    public int countAccounts(String keyword) {
        StringBuilder sql = new StringBuilder("select count(*) from exam_user where 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" and (name like concat('%',?,'%') or code like concat('%',?,'%') or identity like concat('%',?,'%'))");
            params.add(keyword.trim());
            params.add(keyword.trim());
            params.add(keyword.trim());
        }
        return jdbcTemplate.queryForObject(sql.toString(), params.toArray(), Integer.class);
    }

    public int addAccount(ExamUser u) {
        Integer score = "examiner".equals(u.getType())
                ? (u.getExaminerScore() == null ? 10 : Math.max(0, Math.min(10, u.getExaminerScore())))
                : null;
        String dept = "admin".equals(u.getType()) || u.getDepartment() == null || u.getDepartment().trim().isEmpty()
                ? null : u.getDepartment().trim();
        return jdbcTemplate.update(
                "insert into exam_user (name, code, type, password, identity, department, examiner_score, warehouse_id, create_time) values (?,?,?,?,?,?,?,?,coalesce(?,now()))",
                u.getName(), u.getCode(), u.getType(), u.getPassword(), u.getIdentity(), dept, score, u.getWarehouseId(), u.getCreateTime());
    }

    public int updateAccount(Integer id, String name, String code, String password, String type, String identity) {
        return updateAccount(id, name, code, password, type, identity, null);
    }

    public int updateAccount(Integer id, String name, String code, String password, String type,
                             String identity, Integer examinerScore) {
        StringBuilder sql = new StringBuilder("update exam_user set name=?, code=?, type=?, identity=?");
        List<Object> params = new ArrayList<>();
        params.add(name);
        params.add(code);
        params.add(type);
        params.add(identity);
        if (password != null && !password.trim().isEmpty()) {
            sql.append(", password=?");
            params.add(password);
        }
        if ("examiner".equals(type)) {
            // 编辑考官时未传分数则保留现有分数；历史账号为空时补足 10 分。
            if (examinerScore != null) {
                sql.append(", examiner_score=?");
                params.add(Math.max(0, Math.min(10, examinerScore)));
            } else {
                sql.append(", examiner_score=coalesce(examiner_score,10)");
            }
        } else {
            sql.append(", examiner_score=null");
        }
        sql.append(" where id=?");
        params.add(id);
        return jdbcTemplate.update(sql.toString(), params.toArray());
    }

    /** 管理员扣减考官分数，最低为 0，返回受影响行数。 */
    public int deductExaminerScore(Integer id, Integer deductScore) {
        return jdbcTemplate.update(
                "update exam_user set examiner_score=greatest(coalesce(examiner_score,10)-?,0) " +
                        "where id=? and type='examiner'",
                deductScore, id);
    }

    public int updateExaminerScore(Integer id, Integer score) {
        return jdbcTemplate.update(
                "update exam_user set examiner_score=? where id=? and type='examiner'",
                Math.max(0, Math.min(10, score)), id);
    }

    public ExamUser getUserById(Integer id) {
        List<ExamUser> list = jdbcTemplate.query(
                "select * from exam_user where id=?",
                new Object[]{id}, (rs, rowNum) -> {
                    ExamUser u = new ExamUser();
                    u.setId(rs.getInt("id"));
                    u.setWarehouseId((Integer) rs.getObject("warehouse_id"));
                    u.setName(rs.getString("name"));
                    u.setCode(rs.getString("code"));
                    u.setType(rs.getString("type"));
                    u.setIdentity(rs.getString("identity"));
                    u.setExaminerScore((Integer) rs.getObject("examiner_score"));
                    u.setCreateTime(rs.getString("create_time"));
                    return u;
                });
        return list.isEmpty() ? null : list.get(0);
    }

    public int deleteAccount(Integer id) {
        return jdbcTemplate.update("delete from exam_user where id=?", id);
    }

    // ==================== 证书编码库 ====================

    public ExamCertificate getCertByUserPaper(Integer userId, String userName, Integer paperId) {
        String sql = "select * from exam_certificate where paper_id=? and " +
                (userId != null ? "user_id=?" : "user_name=?") +
                " order by id desc limit 1";
        List<Object> params = new ArrayList<>();
        params.add(paperId);
        if (userId != null) params.add(userId);
        else params.add(userName);
        List<ExamCertificate> list = jdbcTemplate.query(sql, params.toArray(), (rs, rowNum) -> mapCert(rs));
        return list.isEmpty() ? null : list.get(0);
    }

    public ExamCertificate getCertByCode(String certCode) {
        List<ExamCertificate> list = jdbcTemplate.query("select * from exam_certificate where cert_code=?",
                new Object[]{certCode}, (rs, rowNum) -> mapCert(rs));
        return list.isEmpty() ? null : list.get(0);
    }

    public ExamCertificate getCertById(Integer id) {
        if (id == null) return null;
        List<ExamCertificate> list = jdbcTemplate.query("select * from exam_certificate where id=?",
                new Object[]{id}, (rs, rowNum) -> mapCert(rs));
        return list.isEmpty() ? null : list.get(0);
    }

    /** 按考生姓名查询可用证书，供考官手机端选择要扣分的证书。 */
    public List<ExamCertificate> listCertsByUserName(String userName) {
        return jdbcTemplate.query(
                "select * from exam_certificate where user_name=? and status<>0 order by id desc",
                new Object[]{userName}, (rs, rowNum) -> mapCert(rs));
    }

    private ExamCertificate mapCert(java.sql.ResultSet rs) throws java.sql.SQLException {
        ExamCertificate c = new ExamCertificate();
        c.setId(rs.getInt("id"));
        c.setWarehouseId((Integer) rs.getObject("warehouse_id"));
        c.setCertCode(rs.getString("cert_code"));
        c.setUserId((Integer) rs.getObject("user_id"));
        c.setUserName(rs.getString("user_name"));
        c.setPaperId(rs.getInt("paper_id"));
        c.setPaperTitle(rs.getString("paper_title"));
        c.setStatus(rs.getInt("status"));
        c.setCertificateScore((Integer) rs.getObject("certificate_score"));
        c.setUsedToday(rs.getInt("used_today"));
        c.setLastUsedTime(rs.getString("last_used_time"));
        c.setCreateTime(rs.getString("create_time"));
        return c;
    }

    public Integer addCertAndGetId(ExamCertificate c) {
        String sql = "insert into exam_certificate (cert_code, user_id, user_name, paper_id, paper_title, status, certificate_score, used_today, warehouse_id, create_time) " +
                "values (?,?,?,?,?,1,?,0,?,?)";
        String code = c.getCertCode();
        Integer userId = c.getUserId();
        String userName = c.getUserName();
        Integer paperId = c.getPaperId();
        String paperTitle = c.getPaperTitle();
        String createTime = c.getCreateTime();
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            java.sql.PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, code);
            ps.setObject(2, userId);
            ps.setString(3, userName);
            ps.setObject(4, paperId);
            ps.setString(5, paperTitle);
            ps.setInt(6, c.getCertificateScore() == null ? 10 : Math.max(0, Math.min(10, c.getCertificateScore())));
            ps.setObject(7, c.getWarehouseId());
            ps.setString(8, createTime);
            return ps;
        }, keyHolder);
        return keyHolder.getKey() == null ? null : keyHolder.getKey().intValue();
    }

    public List<ExamCertificate> listCerts(String keyword, Integer status, Integer usedToday, Integer pageNum, Integer pageSize) {
        StringBuilder sql = new StringBuilder("select * from exam_certificate where status != 0");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" and (cert_code like concat('%',?,'%') or user_name like concat('%',?,'%') or paper_title like concat('%',?,'%'))");
            params.add(keyword.trim());
            params.add(keyword.trim());
            params.add(keyword.trim());
        }
        if (status != null) {
            sql.append(" and status=?");
            params.add(status);
        }
        if (usedToday != null) {
            sql.append(" and used_today=?");
            params.add(usedToday);
        }
        sql.append(" order by id desc limit ?,?");
        params.add((pageNum - 1) * pageSize);
        params.add(pageSize);
        return jdbcTemplate.query(sql.toString(), params.toArray(), (rs, rowNum) -> mapCert(rs));
    }

    public int countCerts(String keyword, Integer status, Integer usedToday) {
        StringBuilder sql = new StringBuilder("select count(*) from exam_certificate where status != 0");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" and (cert_code like concat('%',?,'%') or user_name like concat('%',?,'%') or paper_title like concat('%',?,'%'))");
            params.add(keyword.trim());
            params.add(keyword.trim());
            params.add(keyword.trim());
        }
        if (status != null) {
            sql.append(" and status=?");
            params.add(status);
        }
        if (usedToday != null) {
            sql.append(" and used_today=?");
            params.add(usedToday);
        }
        return jdbcTemplate.queryForObject(sql.toString(), params.toArray(), Integer.class);
    }

    public int countCertsUsedToday() {
        Integer n = jdbcTemplate.queryForObject("select count(*) from exam_certificate where status in (1,2) and used_today=1", Integer.class);
        return n == null ? 0 : n;
    }

    public int countCertsTotal() {
        Integer n = jdbcTemplate.queryForObject("select count(*) from exam_certificate where status in (1,2)", Integer.class);
        return n == null ? 0 : n;
    }

    /** 原子扣减证书分数，最低为 0。 */
    public int deductCertificateScore(Integer id, Integer deductScore) {
        return jdbcTemplate.update(
                "update exam_certificate set certificate_score=greatest(coalesce(certificate_score,10)-?,0) where id=?",
                deductScore, id);
    }

    public int updateCertificateScore(Integer id, Integer score) {
        return jdbcTemplate.update(
                "update exam_certificate set certificate_score=? where id=?",
                Math.max(0, Math.min(10, score)), id);
    }

    public ExamCertificate getCertByUserPaper(Integer userId,String userName,Integer paperId,Integer warehouseId) {
        String sql="select * from exam_certificate where paper_id=? and "+(userId!=null?"user_id=?":"user_name=?"); List<Object> ps=new ArrayList<>();ps.add(paperId);ps.add(userId!=null?userId:userName);
        if(warehouseId!=null){sql+=" and warehouse_id=?";ps.add(warehouseId);} sql+=" order by id desc limit 1";
        List<ExamCertificate> list=jdbcTemplate.query(sql,ps.toArray(),(rs,rowNum)->mapCert(rs)); return list.isEmpty()?null:list.get(0);
    }
    public ExamCertificate getCertByCode(String code,Integer warehouseId) {
        String sql="select * from exam_certificate where cert_code=?"; List<Object> ps=new ArrayList<>();ps.add(code); if(warehouseId!=null){sql+=" and warehouse_id=?";ps.add(warehouseId);}
        List<ExamCertificate> list=jdbcTemplate.query(sql,ps.toArray(),(rs,rowNum)->mapCert(rs)); return list.isEmpty()?null:list.get(0);
    }
    public ExamCertificate getCertById(Integer id,Integer warehouseId) {
        if(id==null)return null; String sql="select * from exam_certificate where id=?";List<Object> ps=new ArrayList<>();ps.add(id);if(warehouseId!=null){sql+=" and warehouse_id=?";ps.add(warehouseId);}
        List<ExamCertificate> list=jdbcTemplate.query(sql,ps.toArray(),(rs,rowNum)->mapCert(rs));return list.isEmpty()?null:list.get(0);
    }
    public List<ExamCertificate> listCertsByUserName(String userName,Integer warehouseId) {
        String sql="select * from exam_certificate where user_name=? and status<>0";List<Object> ps=new ArrayList<>();ps.add(userName);if(warehouseId!=null){sql+=" and warehouse_id=?";ps.add(warehouseId);}sql+=" order by id desc";
        return jdbcTemplate.query(sql,ps.toArray(),(rs,rowNum)->mapCert(rs));
    }
    public List<ExamCertificate> listCerts(String keyword,Integer status,Integer usedToday,Integer pageNum,Integer pageSize,Integer warehouseId) {
        StringBuilder sql=new StringBuilder("select * from exam_certificate where status != 0");List<Object> ps=new ArrayList<>();
        if(warehouseId!=null){sql.append(" and warehouse_id=?");ps.add(warehouseId);} if(keyword!=null&&!keyword.trim().isEmpty()){sql.append(" and (cert_code like concat('%',?,'%') or user_name like concat('%',?,'%') or paper_title like concat('%',?,'%'))");ps.add(keyword.trim());ps.add(keyword.trim());ps.add(keyword.trim());}
        if(status!=null){sql.append(" and status=?");ps.add(status);}if(usedToday!=null){sql.append(" and used_today=?");ps.add(usedToday);}sql.append(" order by id desc limit ?,?");ps.add((pageNum-1)*pageSize);ps.add(pageSize);
        return jdbcTemplate.query(sql.toString(),ps.toArray(),(rs,rowNum)->mapCert(rs));
    }
    public int countCerts(String keyword,Integer status,Integer usedToday,Integer warehouseId) {
        StringBuilder sql=new StringBuilder("select count(*) from exam_certificate where status != 0");List<Object> ps=new ArrayList<>();if(warehouseId!=null){sql.append(" and warehouse_id=?");ps.add(warehouseId);}if(keyword!=null&&!keyword.trim().isEmpty()){sql.append(" and (cert_code like concat('%',?,'%') or user_name like concat('%',?,'%') or paper_title like concat('%',?,'%'))");ps.add(keyword.trim());ps.add(keyword.trim());ps.add(keyword.trim());}if(status!=null){sql.append(" and status=?");ps.add(status);}if(usedToday!=null){sql.append(" and used_today=?");ps.add(usedToday);}Integer n=jdbcTemplate.queryForObject(sql.toString(),ps.toArray(),Integer.class);return n==null?0:n;
    }
    public int countCertsUsedToday(Integer warehouseId) { String sql="select count(*) from exam_certificate where status in (1,2) and used_today=1";List<Object>ps=new ArrayList<>();if(warehouseId!=null){sql+=" and warehouse_id=?";ps.add(warehouseId);}Integer n=jdbcTemplate.queryForObject(sql,ps.toArray(),Integer.class);return n==null?0:n; }
    public int countCertsTotal(Integer warehouseId) { String sql="select count(*) from exam_certificate where status in (1,2)";List<Object>ps=new ArrayList<>();if(warehouseId!=null){sql+=" and warehouse_id=?";ps.add(warehouseId);}Integer n=jdbcTemplate.queryForObject(sql,ps.toArray(),Integer.class);return n==null?0:n; }
    public int deductCertificateScore(Integer id,Integer deductScore,Integer warehouseId) { String sql="update exam_certificate set certificate_score=greatest(coalesce(certificate_score,10)-?,0) where id=?";List<Object>ps=new ArrayList<>();ps.add(deductScore);ps.add(id);if(warehouseId!=null){sql+=" and warehouse_id=?";ps.add(warehouseId);}return jdbcTemplate.update(sql,ps.toArray()); }
    public int updateCertificateScore(Integer id,Integer score,Integer warehouseId) { String sql="update exam_certificate set certificate_score=? where id=?";List<Object>ps=new ArrayList<>();ps.add(Math.max(0,Math.min(10,score)));ps.add(id);if(warehouseId!=null){sql+=" and warehouse_id=?";ps.add(warehouseId);}return jdbcTemplate.update(sql,ps.toArray()); }
    public int updateCertStatus(Integer id,Integer status,Integer warehouseId) { if(warehouseId==null)return updateCertStatus(id,status); return jdbcTemplate.update("update exam_certificate set status=? where id=? and warehouse_id=?",status,id,warehouseId); }
    public int markCertUsed(Integer id,Integer warehouseId) { String now=java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));String sql="update exam_certificate set used_today=1,last_used_time=? where id=? and coalesce(certificate_score,10)>0";List<Object>ps=new ArrayList<>();ps.add(now);ps.add(id);if(warehouseId!=null){sql+=" and warehouse_id=?";ps.add(warehouseId);}return jdbcTemplate.update(sql,ps.toArray()); }

    // ==================== 证书过期 & 刷新 ====================

    /** 超过3天未使用 → 停用(status=2)；超过7天未使用 → 注销(status=0) */
    public int expireCerts() {
        jdbcTemplate.update(
            "update exam_certificate set status=2 where status=1 and last_used_time <> '' " +
            "and STR_TO_DATE(last_used_time, '%Y-%m-%d %H:%i:%s') < DATE_SUB(NOW(), INTERVAL 3 DAY)");
        return jdbcTemplate.update(
            "update exam_certificate set status=0 where status in (1,2) and last_used_time <> '' " +
            "and STR_TO_DATE(last_used_time, '%Y-%m-%d %H:%i:%s') < DATE_SUB(NOW(), INTERVAL 7 DAY)");
    }

    public List<ExamCertificate> listActiveCerts() {
        return jdbcTemplate.query("select * from exam_certificate where status=1 and coalesce(certificate_score,10)>0",
            (rs, rowNum) -> mapCert(rs));
    }

    public int refreshCertCode(Integer id, String newCode) {
        return jdbcTemplate.update("update exam_certificate set cert_code=? where id=?", newCode, id);
    }

    public int updateCertStatus(Integer id, Integer status) {
        return jdbcTemplate.update("update exam_certificate set status=? where id=?", status, id);
    }

    public int markCertUsed(Integer id) {
        String now = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        return jdbcTemplate.update("update exam_certificate set used_today=1, last_used_time=? "
                + "where id=? and coalesce(certificate_score,10)>0", now, id);
    }

    public int resetCertUsedToday() {
        return jdbcTemplate.update("update exam_certificate set used_today=0");
    }
}
