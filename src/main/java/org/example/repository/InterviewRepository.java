package org.example.repository;

import org.example.model.Interview;
import org.example.model.Orders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class InterviewRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Transactional
    public int commitInterview(Interview interview,Integer ages){
        String selectSql = "SELECT * FROM hr_interview_table WHERE personName = ? AND phone = ?";
        String updateSql = "INSERT INTO hr_interview_table (personName,phone,gender,birthDay,education,channel,recommendName,position,interviewDate,ages,interviewStatus) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        List<Interview> interviews = jdbcTemplate.query(selectSql, new Object[]{interview.getPersonName(), interview.getPhone()}, (rs, rowNum) -> {
            Interview interview1 = new Interview();
            interview1.setInterviewDate(rs.getObject("interviewDate", LocalDateTime.class));
            return interview1;
        });
        if (!interviews.isEmpty()) {
            LocalDateTime oldDate = interviews.get(0).getInterviewDate();
            LocalDateTime newDate = interview.getInterviewDate();
            long mulDate = ChronoUnit.DAYS.between(oldDate.toLocalDate(), newDate.toLocalDate());
            if (mulDate > 0) {
                return jdbcTemplate.update(updateSql, interview.getPersonName(), interview.getPhone(), interview.getGender(), interview.getBirthDay(), interview.getEducation(), interview.getChannel(), interview.getRecommendName(), interview.getPosition(),interview.getInterviewDate(),ages,0);
            }else{
                throw new RuntimeException("今天已提交面试");
            }
        }else{
            return jdbcTemplate.update(updateSql, interview.getPersonName(), interview.getPhone(), interview.getGender(), interview.getBirthDay(), interview.getEducation(), interview.getChannel(), interview.getRecommendName(), interview.getPosition(),interview.getInterviewDate(),ages,0);
        }

    }

    public int userLogin(Interview interview){
        String sql = "SELECT * FROM hr_users_table WHERE userName = ? AND userPwd = ?";
        String updateSql = "UPDATE hr_users_table SET open_id = ? WHERE userName = ?";
        List<Interview> interviews = jdbcTemplate.query(sql, new Object[]{interview.getUserName(), interview.getUserPwd()}, (rs, rowNum) -> {
            Interview interview1 = new Interview();
            interview1.setPersonName(rs.getString("userName"));
            return interview1;
        });
        if (!interviews.isEmpty()) {
            return jdbcTemplate.update(updateSql, interview.getOpenid(), interview.getUserName());
        }else{
            throw new RuntimeException("用户名或密码错误");
        }
    }

    public List<Interview> getCommitListAll(){
        String sql = "SELECT * FROM hr_interview_table where interviewStatus = 0 or interviewStatus = 1 or interviewStatus = 2 ORDER BY interviewDate desc";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Interview interview = new Interview();
            interview.setPersonName(rs.getString("personName"));
            interview.setPosition(rs.getString("position"));
            interview.setInterviewDate(rs.getObject("interviewDate", LocalDateTime.class));
            interview.setInterviewStatus(rs.getInt("interviewStatus"));
            interview.setInterViewId(rs.getInt("hr_interview_id"));
            return interview;
        });
    }
    public List<Interview> getCommitList(Interview interview){
        String sql = "SELECT * FROM hr_interview_remark_view where interviewer = ? and (interviewStatus = 0 or interviewStatus = 1 or interviewStatus = 2) ORDER BY interviewDate desc";
        return jdbcTemplate.query(sql,new Object[]{interview.getUserName()}, (rs, rowNum) -> {
            Interview interviews = new Interview();
            interviews.setPersonName(rs.getString("personName"));
            interviews.setPosition(rs.getString("position"));
            interviews.setInterViewId(rs.getInt("hr_interview_id"));
            interviews.setInterviewer(rs.getString("interviewer"));
            interviews.setInterviewDate(rs.getObject("interviewDate", LocalDateTime.class));
            interviews.setInterviewStatus(rs.getInt("interviewStatus"));
            return interviews;
        });
    }
    public List<Interview> getCompleteListAll(){
        String sql = "SELECT * FROM hr_interview_table where interviewStatus = 3 ";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Interview interview = new Interview();
            interview.setPersonName(rs.getString("personName"));
            interview.setPosition(rs.getString("position"));
            interview.setInterviewDate(rs.getObject("interviewDate", LocalDateTime.class));
            interview.setInterviewStatus(rs.getInt("interviewStatus"));
            interview.setInterViewId(rs.getInt("hr_interview_id"));
            return interview;
        });
    }
    public List<Interview> getCompleteList(Interview interview){
        String sql = "SELECT * FROM hr_interview_remark_view where interviewer = ? and interviewStatus = 3";
        return jdbcTemplate.query(sql,new Object[]{interview.getUserName()}, (rs, rowNum) -> {
            Interview interviews = new Interview();
            interviews.setPersonName(rs.getString("personName"));
            interviews.setPosition(rs.getString("position"));
            interviews.setInterViewId(rs.getInt("hr_interview_id"));
            interviews.setInterviewer(rs.getString("interviewer"));
            interviews.setInterviewDate(rs.getObject("interviewDate", LocalDateTime.class));
            interviews.setInterviewStatus(rs.getInt("interviewStatus"));
            return interviews;
        });
    }
    public List<Interview> getDetailData(Interview interview){
        String sql = "SELECT * FROM hr_interview_table where hr_interview_id = ?";
        return jdbcTemplate.query(sql, new Object[]{interview.getInterViewId()},(rs, rowNum) -> {
            Interview interviews = new Interview();
            interviews.setPersonName(rs.getString("personName"));
            interviews.setPhone(rs.getString("phone"));
            interviews.setGender(rs.getString("gender"));
            interviews.setBirthDay(rs.getObject("birthDay", LocalDate.class));
            interviews.setEducation(rs.getString("education"));
            interviews.setChannel(rs.getString("channel"));
            interviews.setRecommendName(rs.getString("recommendName"));
            interviews.setPosition(rs.getString("position"));
            interviews.setInterviewDate(rs.getObject("interviewDate", LocalDateTime.class));
            interviews.setAges(rs.getInt("ages"));
            interviews.setInterviewStatus(rs.getInt("interviewStatus"));
            interviews.setInterViewId(rs.getInt("hr_interview_id"));
            return interviews;
        });
    }
    public List<Interview> getCompleteDetailData(Interview interview){
        String sql = "SELECT * FROM hr_interview_remark_allData_view where hr_interview_id = ?";
        return jdbcTemplate.query(sql, new Object[]{interview.getInterViewId()},(rs, rowNum) -> {
            Interview interviews = new Interview();
            interviews.setPersonName(rs.getString("personName"));
            interviews.setPhone(rs.getString("phone"));
            interviews.setGender(rs.getString("gender"));
            interviews.setEducation(rs.getString("education"));
            interviews.setChannel(rs.getString("channel"));
            interviews.setRecommendName(rs.getString("recommendName"));
            interviews.setPosition(rs.getString("position"));
            interviews.setAges(rs.getInt("ages"));
            interviews.setInterviewStatus(rs.getInt("interviewStatus"));
            interviews.setInterViewId(rs.getInt("hr_interview_id"));
            interviews.setSuggest(rs.getString("suggest"));
            interviews.setRemark(rs.getString("remark"));
            interviews.setIsTry(rs.getString("isTry"));
            interviews.setIsPass(rs.getString("isPass"));
            interviews.setInterviewer(rs.getString("interviewer"));
            return interviews;
        });
    }
    @Transactional
    public int pushInterview(Interview interview){
        String updateSql = "UPDATE hr_interview_table SET interviewStatus = 1 WHERE hr_interview_id = ?";
        String selectSql = "SELECT * FROM hr_remark_table WHERE hr_interview_id = ?";
        String updateRemarkSql = "UPDATE hr_remark_table SET interviewer = ? WHERE hr_interview_id = ?";
        String insertSql = "INSERT INTO hr_remark_table (hr_interview_id,interviewer) VALUES (?, ?)";
        jdbcTemplate.update(updateSql, interview.getInterViewId());
        List<Interview> interviews = jdbcTemplate.query(selectSql, new Object[]{interview.getInterViewId()}, (rs, rowNum) -> {
            Interview interview1 = new Interview();
            interview1.setPersonName(rs.getString("interviewer"));
            return interview1;
        });
        if (interviews.isEmpty()) {
            return jdbcTemplate.update(insertSql, interview.getInterViewId(), interview.getInterviewer());
        }else{
            return jdbcTemplate.update(updateRemarkSql, interview.getInterviewer(), interview.getInterViewId());
        }
    }
    @Transactional
    public int commitRemark(Interview interview){
        String interviewSql = "UPDATE hr_interview_table SET interviewStatus = ? WHERE hr_interview_id = ?";
        String remarkSql = "UPDATE hr_remark_table SET suggest = ?,remark = ?,isTry = ? WHERE hr_interview_id = ?";
        String remarkCompleteSql = "UPDATE hr_remark_table SET suggest = ?,remark = ?,isTry = ?,isPass =? WHERE hr_interview_id = ?";
        String remarkCompleteSql2 = "UPDATE hr_remark_table SET suggest = ?,remark = ?,isTry = ?,isPass =?,atTime =? WHERE hr_interview_id = ?";

        if(interview.getSuggest().equals("不推荐录用")){
            jdbcTemplate.update(interviewSql, 3, interview.getInterViewId());
            return jdbcTemplate.update(remarkCompleteSql, interview.getSuggest(), interview.getRemark(), interview.getIsTry(),"否", interview.getInterViewId());
        }else if(interview.getSuggest().equals("建议转岗")){
            jdbcTemplate.update(interviewSql, 0, interview.getInterViewId());
            return jdbcTemplate.update(remarkSql, interview.getSuggest(), interview.getRemark(), interview.getIsTry(), interview.getInterViewId());
        }else if(interview.getSuggest().equals("推荐录用") && interview.getIsTry().equals("true")){
            jdbcTemplate.update(interviewSql, 2, interview.getInterViewId());
            return jdbcTemplate.update(remarkSql, interview.getSuggest(), interview.getRemark(), interview.getIsTry(), interview.getInterViewId());
        }else{
            jdbcTemplate.update(interviewSql, 3, interview.getInterViewId());
            return jdbcTemplate.update(remarkCompleteSql2, interview.getSuggest(), interview.getRemark(), interview.getIsTry(), "是",interview.getAtTime(),interview.getInterViewId());
        }
    }
    @Transactional
    public int commitProbation(Interview interview){
        String interviewSql = "UPDATE hr_interview_table SET interviewStatus = 3 WHERE hr_interview_id = ?";
        String remarkSql = "UPDATE hr_remark_table SET isPass = ?, atTime = ? WHERE hr_interview_id = ?";
        String remarkSql2 = "UPDATE hr_remark_table SET isPass = ?  WHERE hr_interview_id = ?";
        jdbcTemplate.update(interviewSql, interview.getInterViewId());
        if(interview.getIsPass().equals("是")){
            return jdbcTemplate.update(remarkSql, interview.getIsPass(), interview.getAtTime(), interview.getInterViewId());
        }else{
            return jdbcTemplate.update(remarkSql2, interview.getIsPass(), interview.getInterViewId());
        }
    }
    public int startProbation(Interview interview){
        String selectSql = "SELECT * FROM hr_interview_remark_allData_view WHERE personName = ? and phone = ? and interviewStatus = 2";
        String updateSql = "UPDATE hr_remark_table SET tryStartTime = ? WHERE hr_interview_id = ?";
        List<Interview> interviews = jdbcTemplate.query(selectSql, new Object[]{interview.getPersonName(), interview.getPhone()}, (rs, rowNum) -> {
            Interview interview1 = new Interview();
            interview1.setInterViewId(rs.getInt("hr_interview_id"));
            return interview1;
        });
        if(interviews.isEmpty()){
            throw new RuntimeException("该用户没有待试岗记录");
        }else{
            return jdbcTemplate.update(updateSql, interview.getTryStartTime(),interviews.get(0).getInterViewId());
        }
    }
    public int endProbation(Interview interview){
        String selectSql = "SELECT * FROM hr_interview_remark_allData_view WHERE personName = ? and phone = ? and interviewStatus = 2";
        String updateSql = "UPDATE hr_remark_table SET tryEndTime = ? WHERE hr_interview_id = ?";
        List<Interview> interviews = jdbcTemplate.query(selectSql, new Object[]{interview.getPersonName(), interview.getPhone()}, (rs, rowNum) -> {
            Interview interview1 = new Interview();
            interview1.setInterViewId(rs.getInt("hr_interview_id"));
            return interview1;
        });
        if(interviews.isEmpty()){
            throw new RuntimeException("该用户没有试岗记录");
        }else{
            return jdbcTemplate.update(updateSql, interview.getTryEndTime(),interviews.get(0).getInterViewId());
        }
    }
    @Transactional
    public int outInterview(Interview interview){

        String interviewSql =
                "UPDATE hr_interview_table SET interviewStatus = ? WHERE hr_interview_id = ?";

        String selectSql =
                "SELECT * FROM hr_remark_table WHERE hr_interview_id = ?";

        String updateSql =
                "UPDATE hr_remark_table SET interviewer = ?, suggest = '不推荐录用', remark = ?, isPass = ? WHERE hr_interview_id = ?";

        String insertSql =
                "INSERT INTO hr_remark_table (hr_interview_id, interviewer, suggest, remark, isPass) VALUES (?, ?, ?, ?, ?)";

        // 1. 更新面试状态
        jdbcTemplate.update(interviewSql, 3, interview.getInterViewId());

        // 2. 查询是否存在
        List<Interview> interviews = jdbcTemplate.query(
                selectSql,
                new Object[]{interview.getInterViewId()},
                (rs, rowNum) -> {
                    Interview interview1 = new Interview();
                    interview1.setInterViewId(rs.getInt("hr_interview_id"));
                    return interview1;
                }
        );

        if(interviews.isEmpty()){
            // 不存在 → INSERT
            return jdbcTemplate.update(
                    insertSql,
                    interview.getInterViewId(),
                    interview.getInterviewer(),
                    "不推荐录用",
                    interview.getRemark(),
                    "否"
            );
        }else{
            // 存在 → UPDATE
            return jdbcTemplate.update(
                    updateSql,
                    interview.getInterviewer(),
                    interview.getRemark(),
                    "否",
                    interview.getInterViewId()
            );
        }
    }
    public Map<String, Object> checkAllRecord(Interview interview,Long pageNum, Long offset){
        Map<String, Object> result = new HashMap<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM hr_interview_remark_allData_view WHERE 1=1");
        StringBuilder countSql = new StringBuilder("SELECT count(*) FROM hr_interview_remark_allData_view WHERE 1=1");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if(interview.getCreateTime() != null && !interview.getCreateTime().isEmpty()){
            sql.append(" and interviewDate between ? and ? ");
            countSql.append(" and interviewDate between ? and ? ");
            params.add(interview.getCreateTime());
            params.add(interview.getStatusTime());
            countParams.add(interview.getCreateTime());
            countParams.add(interview.getStatusTime());
        }

        if(interview.getPersonName() != null && !interview.getPersonName().isEmpty()){
            sql.append(" and personName like ? ");
            countSql.append(" and personName like ? ");
            params.add("%"+interview.getPersonName()+"%");
            countParams.add("%"+interview.getPersonName()+"%");
        }

        if(interview.getPosition() != null && !interview.getPosition().isEmpty()){
            sql.append(" and position = ? ");
            countSql.append(" and position = ? ");
            params.add(interview.getPosition());
            countParams.add(interview.getPosition());
        }

        if(interview.getChannel() != null && !interview.getChannel().isEmpty()){
            sql.append(" and channel = ? ");
            countSql.append(" and channel = ? ");
            params.add(interview.getChannel());
            countParams.add(interview.getChannel());
        }

        if(interview.getIsPass() != null && !interview.getIsPass().isEmpty()){
            sql.append(" and isPass = ?");
            countSql.append(" and isPass = ? ");
            params.add(interview.getIsPass());
            countParams.add(interview.getIsPass());
        }

        sql.append(" order by interviewDate desc limit ?, ?");
        params.add(offset);
        params.add(pageNum);

        List<Interview> interviews = jdbcTemplate.query(sql.toString(), params.toArray(), (rs, rowNum) -> {
                    Interview interview1 = new Interview();
                    interview1.setInterViewId(rs.getInt("hr_interview_id"));
                    interview1.setPersonName(rs.getString("personName"));
                    interview1.setPhone(rs.getString("phone"));
                    interview1.setGender(rs.getString("gender"));
                    interview1.setAges(rs.getInt("ages"));
                    interview1.setEducation(rs.getString("education"));
                    interview1.setRecommendName(rs.getString("recommendName"));
                    interview1.setPosition(rs.getString("position"));
                    interview1.setChannel(rs.getString("channel"));
                    interview1.setIsPass(rs.getString("isPass"));
                    interview1.setInterviewer(rs.getString("interviewer"));
                    interview1.setSuggest(rs.getString("suggest"));
                    interview1.setRemark(rs.getString("remark"));
                    interview1.setInterviewStatus(rs.getInt("interviewStatus"));
                    interview1.setInterviewDate(rs.getObject("interviewDate",LocalDateTime.class));
                    return interview1;
                }
        );

        Integer total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);

        result.put("list", interviews);
        result.put("total", total == null ? 0 : total);
        return result;
    }


}
