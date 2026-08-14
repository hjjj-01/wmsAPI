package org.example.repository;

import org.example.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class ExamRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ==================== 题库管理 ====================

    public int addQuestion(ExamQuestion q) {
        String sql = "insert into exam_question (type, title, options, answer, score, category) values (?,?,?,?,?,?)";
        return jdbcTemplate.update(sql, q.getType(), q.getTitle(), q.getOptions(), q.getAnswer(), q.getScore(), q.getCategory());
    }

    public int updateQuestion(ExamQuestion q) {
        String sql = "update exam_question set type=?, title=?, options=?, answer=?, score=?, category=? where id=?";
        return jdbcTemplate.update(sql, q.getType(), q.getTitle(), q.getOptions(), q.getAnswer(), q.getScore(), q.getCategory(), q.getId());
    }

    public int deleteQuestion(Integer id) {
        return jdbcTemplate.update("update exam_question set deleted=1 where id=?", id);
    }

    public List<ExamQuestion> listQuestions(String type, String keyword, Integer pageNum, Integer pageSize) {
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
        sql.append(" order by id desc limit ?,?");
        params.add((pageNum - 1) * pageSize);
        params.add(pageSize);
        return jdbcTemplate.query(sql.toString(), params.toArray(), (rs, rowNum) -> {
            ExamQuestion q = new ExamQuestion();
            q.setId(rs.getInt("id"));
            q.setType(rs.getString("type"));
            q.setTitle(rs.getString("title"));
            q.setOptions(rs.getString("options"));
            q.setAnswer(rs.getString("answer"));
            q.setScore(rs.getInt("score"));
            q.setCategory(rs.getString("category"));
            q.setCreateTime(rs.getString("create_time"));
            return q;
        });
    }

    public int countQuestions(String type, String keyword) {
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
        return jdbcTemplate.queryForObject(sql.toString(), params.toArray(), Integer.class);
    }

    public ExamQuestion getQuestionById(Integer id) {
        List<ExamQuestion> list = jdbcTemplate.query("select * from exam_question where id=? and deleted=0",
                new Object[]{id}, (rs, rowNum) -> {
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
        return jdbcTemplate.query(sql.toString(), ids.toArray(), (rs, rowNum) -> {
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
    }

    public List<ExamQuestion> getRandomQuestions(String type, int limit) {
        return jdbcTemplate.query("select * from exam_question where deleted=0 and type=? order by rand() limit ?",
                new Object[]{type, limit}, (rs, rowNum) -> {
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
    }

    // ==================== 考试管理 ====================

    public int addPaper(ExamPaper p) {
        String sql = "insert into exam_paper (title, duration, total_score, pass_score, status) values (?,?,?,?,?)";
        return jdbcTemplate.update(sql, p.getTitle(), p.getDuration(), p.getTotalScore(), p.getPassScore(), p.getStatus());
    }

    public Integer addPaperAndGetId(ExamPaper p) {
        String sql = "insert into exam_paper (title, duration, total_score, pass_score, status) values (?,?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            java.sql.PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, p.getTitle());
            ps.setObject(2, p.getDuration());
            ps.setObject(3, p.getTotalScore());
            ps.setObject(4, p.getPassScore());
            ps.setObject(5, p.getStatus());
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
                    u.setName(rs.getString("name"));
                    u.setCode(rs.getString("code"));
                    u.setType(rs.getString("type"));
                    u.setExaminerScore((Integer) rs.getObject("examiner_score"));
                    return u;
                });
        return list.isEmpty() ? null : list.get(0);
    }

    public List<ExamUser> listExaminers() {
        return jdbcTemplate.query("select id,name,code,type,examiner_score,create_time from exam_user where type='examiner' order by id desc",
                (rs, rowNum) -> {
                    ExamUser u = new ExamUser();
                    u.setId(rs.getInt("id"));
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
        return jdbcTemplate.update("insert into exam_user (name, code, type, password, examiner_score) values (?,?,?,?,?)",
                user.getName(), user.getCode(), user.getType(), user.getPassword(), score);
    }

    public ExamUser getUserByNameCode(String name, String code) {
        List<ExamUser> list = jdbcTemplate.query(
                "select * from exam_user where name=? and code=?",
                new Object[]{name, code}, (rs, rowNum) -> {
                    ExamUser u = new ExamUser();
                    u.setId(rs.getInt("id"));
                    u.setName(rs.getString("name"));
                    u.setCode(rs.getString("code"));
                    u.setType(rs.getString("type"));
                    u.setExaminerScore((Integer) rs.getObject("examiner_score"));
                    return u;
                });
        return list.isEmpty() ? null : list.get(0);
    }

    // ==================== 考试记录 ====================

    public int addRecord(ExamRecord r) {
        String sql = "insert into exam_record (paper_id, paper_title, user_id, user_name, user_code, status, start_time) values (?,?,?,?,?,?,?)";
        return jdbcTemplate.update(sql, r.getPaperId(), r.getPaperTitle(), r.getUserId(), r.getUserName(), r.getUserCode(), r.getStatus(), r.getStartTime());
    }

    public Integer addRecordAndGetId(ExamRecord r) {
        String sql = "insert into exam_record (paper_id, paper_title, user_id, user_name, user_code, status, start_time) values (?,?,?,?,?,?,?)";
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
            r.setPaperId(rs.getInt("paper_id"));
            r.setStatus(rs.getString("status"));
            r.setStartTime(rs.getString("start_time"));
            r.setUserName(rs.getString("user_name"));
            return r;
        });
        return list.isEmpty() ? null : list.get(0);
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

    // ==================== 答案管理 ====================

    public int addAnswer(ExamAnswer a) {
        String sql = "insert into exam_answer (record_id, question_id, question_type, user_answer, correct_answer, is_correct, score) values (?,?,?,?,?,?,?)";
        return jdbcTemplate.update(sql, a.getRecordId(), a.getQuestionId(), a.getQuestionType(), a.getUserAnswer(), a.getCorrectAnswer(), a.getIsCorrect(), a.getScore());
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
        StringBuilder sql = new StringBuilder("select id,name,code,type,identity,examiner_score,create_time from exam_user where 1=1");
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
        return jdbcTemplate.update(
                "insert into exam_user (name, code, type, password, identity, examiner_score, create_time) values (?,?,?,?,?,?,?)",
                u.getName(), u.getCode(), u.getType(), u.getPassword(), u.getIdentity(), score, u.getCreateTime());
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
        String sql = "insert into exam_certificate (cert_code, user_id, user_name, paper_id, paper_title, status, certificate_score, used_today, create_time) " +
                "values (?,?,?,?,?,1,?,0,?)";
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
            ps.setString(7, createTime);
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
