package org.example.repository;

import org.example.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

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
        String sql = "insert into exam_paper (title, duration, total_score, status) values (?,?,?,?)";
        return jdbcTemplate.update(sql, p.getTitle(), p.getDuration(), p.getTotalScore(), p.getStatus());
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
                    u.setPassword(rs.getString("password"));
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
                    return u;
                });
        return list.isEmpty() ? null : list.get(0);
    }

    public int addUser(ExamUser user) {
        return jdbcTemplate.update("insert into exam_user (name, code, type, password) values (?,?,?,?)",
                user.getName(), user.getCode(), user.getType(), user.getPassword());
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
                    return u;
                });
        return list.isEmpty() ? null : list.get(0);
    }

    // ==================== 考试记录 ====================

    public int addRecord(ExamRecord r) {
        String sql = "insert into exam_record (paper_id, paper_title, user_id, user_name, user_code, status, start_time) values (?,?,?,?,?,?,?)";
        return jdbcTemplate.update(sql, r.getPaperId(), r.getPaperTitle(), r.getUserId(), r.getUserName(), r.getUserCode(), r.getStatus(), r.getStartTime());
    }

    public Integer getLastRecordId() {
        return jdbcTemplate.queryForObject("select last_insert_id()", Integer.class);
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
            r.setScore(rs.getInt("score"));
            r.setStatus(rs.getString("status"));
            r.setStartTime(rs.getString("start_time"));
            r.setEndTime(rs.getString("end_time"));
            r.setDurationUsed(rs.getInt("duration_used"));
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
        List<ExamRecord> list = jdbcTemplate.query("select * from exam_record where id=?",
                new Object[]{id}, (rs, rowNum) -> {
                    ExamRecord r = new ExamRecord();
                    r.setId(rs.getInt("id"));
                    r.setPaperId(rs.getInt("paper_id"));
                    r.setPaperTitle(rs.getString("paper_title"));
                    r.setUserId(rs.getInt("user_id"));
                    r.setUserName(rs.getString("user_name"));
                    r.setUserCode(rs.getString("user_code"));
                    r.setScore(rs.getInt("score"));
                    r.setStatus(rs.getString("status"));
                    r.setStartTime(rs.getString("start_time"));
                    r.setEndTime(rs.getString("end_time"));
                    r.setDurationUsed(rs.getInt("duration_used"));
                    return r;
                });
        return list.isEmpty() ? null : list.get(0);
    }

    public List<ExamRecord> getUserRecords(Integer userId, String userName) {
        String sql = "select * from exam_record where user_id=? or user_name=? order by id desc";
        return jdbcTemplate.query(sql, new Object[]{userId, userName}, (rs, rowNum) -> {
            ExamRecord r = new ExamRecord();
            r.setId(rs.getInt("id"));
            r.setPaperId(rs.getInt("paper_id"));
            r.setPaperTitle(rs.getString("paper_title"));
            r.setScore(rs.getInt("score"));
            r.setStartTime(rs.getString("start_time"));
            r.setEndTime(rs.getString("end_time"));
            r.setDurationUsed(rs.getInt("duration_used"));
            return r;
        });
    }

    // ==================== 答案管理 ====================

    public int addAnswer(ExamAnswer a) {
        String sql = "insert into exam_answer (record_id, question_id, question_type, user_answer, correct_answer, is_correct, score) values (?,?,?,?,?,?,?)";
        return jdbcTemplate.update(sql, a.getRecordId(), a.getQuestionId(), a.getQuestionType(), a.getUserAnswer(), a.getCorrectAnswer(), a.getIsCorrect(), a.getScore());
    }

    public List<Map<String, Object>> listAnswersByRecord(Integer recordId) {
        String sql = "select a.*, q.title, q.type from exam_answer a left join exam_question q on a.question_id = q.id where a.record_id=?";
        return jdbcTemplate.queryForList(sql, recordId);
    }

    public int updateAnswerScore(Integer answerId, Integer score) {
        String sql = "update exam_answer set score=?, is_correct=1 where id=?";
        return jdbcTemplate.update(sql, score, answerId);
    }

    public int sumRecordScore(Integer recordId) {
        Integer sum = jdbcTemplate.queryForObject(
                "select coalesce(sum(score),0) from exam_answer where record_id=?",
                new Object[]{recordId}, Integer.class);
        return sum == null ? 0 : sum;
    }
}
