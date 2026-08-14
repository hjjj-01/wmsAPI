package org.example.controller;

import org.example.model.*;
import org.example.repository.ExamRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/exam")
public class ExamController {
    @Autowired
    private ExamRepository examRepository;

    private String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    private Integer parseInteger(Object value) {
        if (value == null || value.toString().trim().isEmpty()) return null;
        return Integer.parseInt(value.toString().trim());
    }

    // ==================== 登录 ====================

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String name = params.get("name");
            String code = params.get("code");
            if (name == null || name.trim().isEmpty()) {
                response.put("code", 400);
                response.put("message", "姓名不能为空");
                return ResponseEntity.ok(response);
            }
            name = name.trim();
            code = code == null ? "" : code.trim();
            String type = params.get("type");

            if ("admin".equals(type)) {
                String password = params.get("password");
                ExamUser user = examRepository.adminLogin(name, password);
                if (user == null) {
                    response.put("code", 400);
                    response.put("message", "账号或密码错误");
                    return ResponseEntity.ok(response);
                }
                response.put("code", 200);
                response.put("data", user);
                response.put("message", "登录成功");
            } else {
                // 考生登录：仅在数据库已存在该姓名账号时允许登录，不允许私自新增账号
                ExamUser user = examRepository.getUserByName(name);
                if (user == null) {
                    response.put("code", 400);
                    response.put("message", "账号不存在，请联系管理员开通");
                    return ResponseEntity.ok(response);
                }
                response.put("code", 200);
                response.put("data", user);
                response.put("message", "登录成功");
            }
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    // ==================== 题库管理 ====================

    @PostMapping("/question/add")
    public ResponseEntity<?> addQuestion(@RequestBody ExamQuestion question) {
        Map<String, Object> response = new HashMap<>();
        try {
            examRepository.addQuestion(question);
            response.put("code", 200);
            response.put("message", "添加成功");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/question/update")
    public ResponseEntity<?> updateQuestion(@RequestBody ExamQuestion question) {
        Map<String, Object> response = new HashMap<>();
        try {
            examRepository.updateQuestion(question);
            response.put("code", 200);
            response.put("message", "更新成功");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/question/delete")
    public ResponseEntity<?> deleteQuestion(@RequestBody Map<String, Integer> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            examRepository.deleteQuestion(params.get("id"));
            response.put("code", 200);
            response.put("message", "删除成功");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/question/list")
    public ResponseEntity<?> listQuestions(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String type = (String) params.get("type");
            String keyword = (String) params.get("keyword");
            Integer pageNum = params.get("pageNum") == null ? 1 : Integer.parseInt(params.get("pageNum").toString());
            Integer pageSize = params.get("pageSize") == null ? 20 : Integer.parseInt(params.get("pageSize").toString());

            List<ExamQuestion> list = examRepository.listQuestions(type, keyword, pageNum, pageSize);
            int count = examRepository.countQuestions(type, keyword);

            response.put("code", 200);
            response.put("data", list);
            response.put("count", count);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/question/detail")
    public ResponseEntity<?> questionDetail(@RequestBody Map<String, Integer> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            ExamQuestion q = examRepository.getQuestionById(params.get("id"));
            response.put("code", 200);
            response.put("data", q);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/question/batchAdd")
    public ResponseEntity<?> batchAddQuestions(@RequestBody List<ExamQuestion> questions) {
        Map<String, Object> response = new HashMap<>();
        try {
            int count = 0;
            for (ExamQuestion q : questions) {
                examRepository.addQuestion(q);
                count++;
            }
            response.put("code", 200);
            response.put("message", "成功导入 " + count + " 道题目");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    // ==================== 考试管理 ====================

    @PostMapping("/paper/add")
    public ResponseEntity<?> addPaper(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            ExamPaper paper = new ExamPaper();
            paper.setTitle((String) params.get("title"));
            paper.setDuration(params.get("duration") == null ? 60 : Integer.parseInt(params.get("duration").toString()));
            paper.setTotalScore(params.get("totalScore") == null ? 100 : Integer.parseInt(params.get("totalScore").toString()));
            paper.setPassScore(params.get("passScore") == null ? 60 : Integer.parseInt(params.get("passScore").toString()));
            if (paper.getPassScore() < 0 || paper.getPassScore() > paper.getTotalScore()) {
                response.put("code", 400);
                response.put("message", "通过分数必须在0到总分之间");
                return ResponseEntity.ok(response);
            }
            paper.setStatus(0);
            Integer paperId = examRepository.addPaperAndGetId(paper);

            @SuppressWarnings("unchecked")
            List<Integer> questionIds = (List<Integer>) params.get("questionIds");
            if (questionIds != null && !questionIds.isEmpty()) {
                List<ExamQuestion> questions = examRepository.getQuestionsByIds(questionIds);
                int order = 1;
                int totalScore = 0;
                Set<Integer> validIds = new HashSet<>();
                for (ExamQuestion q : questions) {
                    if (q.getId() != null) validIds.add(q.getId());
                }
                for (Integer qid : questionIds) {
                    if (qid == null || !validIds.contains(qid)) continue;
                    int score = 10;
                    for (ExamQuestion q : questions) {
                        if (q.getId().equals(qid)) {
                            score = q.getScore() == null ? 10 : q.getScore();
                            break;
                        }
                    }
                    examRepository.addPaperQuestion(paperId, qid, order++, score);
                    totalScore += score;
                }
                examRepository.updatePaperQuestionCount(paperId, order - 1);
                ExamPaper updatePaper = new ExamPaper();
                updatePaper.setId(paperId);
                updatePaper.setTotalScore(totalScore);
                examRepository.updatePaper(updatePaper);
            }

            response.put("code", 200);
            response.put("message", "创建成功");
            response.put("data", paperId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/paper/random")
    public ResponseEntity<?> createRandomPaper(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            ExamPaper paper = new ExamPaper();
            paper.setTitle((String) params.get("title"));
            paper.setDuration(params.get("duration") == null ? 60 : Integer.parseInt(params.get("duration").toString()));
            paper.setTotalScore(100);
            paper.setPassScore(params.get("passScore") == null ? 60 : Integer.parseInt(params.get("passScore").toString()));
            if (paper.getPassScore() < 0 || paper.getPassScore() > paper.getTotalScore()) {
                response.put("code", 400);
                response.put("message", "通过分数必须在0到总分之间");
                return ResponseEntity.ok(response);
            }
            paper.setStatus(0);
            Integer paperId = examRepository.addPaperAndGetId(paper);

            @SuppressWarnings("unchecked")
            Map<String, Integer> counts = (Map<String, Integer>) params.get("counts");
            int order = 1;
            int totalScore = 0;
            int totalCount = 0;
            if (counts != null) {
                for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                    String type = entry.getKey();
                    int num = entry.getValue();
                    if (num > 0) {
                        List<ExamQuestion> questions = examRepository.getRandomQuestions(type, num);
                        for (ExamQuestion q : questions) {
                            int score = q.getScore() == null ? 10 : q.getScore();
                            examRepository.addPaperQuestion(paperId, q.getId(), order++, score);
                            totalScore += score;
                        }
                        totalCount += questions.size();
                    }
                }
            }
            examRepository.updatePaperQuestionCount(paperId, totalCount);
            ExamPaper updatePaper = new ExamPaper();
            updatePaper.setId(paperId);
            updatePaper.setTotalScore(totalScore);
            examRepository.updatePaper(updatePaper);

            response.put("code", 200);
            response.put("message", "随机组卷成功");
            response.put("data", paperId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/paper/update")
    public ResponseEntity<?> updatePaper(@RequestBody ExamPaper paper) {
        Map<String, Object> response = new HashMap<>();
        try {
            examRepository.updatePaper(paper);
            response.put("code", 200);
            response.put("message", "更新成功");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/paper/delete")
    public ResponseEntity<?> deletePaper(@RequestBody Map<String, Integer> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            examRepository.deletePaper(params.get("id"));
            response.put("code", 200);
            response.put("message", "删除成功");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/paper/list")
    public ResponseEntity<?> listPapers(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer status = params.get("status") == null ? null : Integer.parseInt(params.get("status").toString());
            Integer pageNum = params.get("pageNum") == null ? 1 : Integer.parseInt(params.get("pageNum").toString());
            Integer pageSize = params.get("pageSize") == null ? 20 : Integer.parseInt(params.get("pageSize").toString());

            List<ExamPaper> list = examRepository.listPapers(status, pageNum, pageSize);
            int count = examRepository.countPapers(status);

            response.put("code", 200);
            response.put("data", list);
            response.put("count", count);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/paper/detail")
    public ResponseEntity<?> paperDetail(@RequestBody Map<String, Integer> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer paperId = params.get("id");
            ExamPaper paper = examRepository.getPaperById(paperId);
            List<Map<String, Object>> questions = examRepository.listPaperQuestions(paperId);

            Map<String, Object> data = new HashMap<>();
            data.put("paper", paper);
            data.put("questions", questions);

            response.put("code", 200);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/paper/publish")
    public ResponseEntity<?> publishPaper(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer id = Integer.parseInt(params.get("id").toString());
            Integer status = Integer.parseInt(params.get("status").toString());
            ExamPaper paper = new ExamPaper();
            paper.setId(id);
            paper.setStatus(status);
            examRepository.updatePaper(paper);
            response.put("code", 200);
            response.put("message", status == 1 ? "发布成功" : "撤回成功");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    // ==================== 考试作答 ====================

    @PostMapping("/record/start")
    public ResponseEntity<?> startExam(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer paperId = Integer.parseInt(params.get("paperId").toString());
            String userName = (String) params.get("userName");
            String userCode = (String) params.get("userCode");
            Integer userId = params.get("userId") == null ? null : Integer.parseInt(params.get("userId").toString());

            ExamPaper paper = examRepository.getPaperById(paperId);
            if (paper == null) {
                response.put("code", 400);
                response.put("message", "考试不存在");
                return ResponseEntity.ok(response);
            }
            if (!Integer.valueOf(1).equals(paper.getStatus())) {
                response.put("code", 400);
                response.put("message", "考试尚未发布");
                return ResponseEntity.ok(response);
            }
            if (userName == null || userName.trim().isEmpty()) {
                response.put("code", 400);
                response.put("message", "考生信息不能为空");
                return ResponseEntity.ok(response);
            }
            userName = userName.trim();
            userCode = userCode == null ? "" : userCode.trim();
            ExamRecord existingRecord = examRepository.getUserPaperRecord(paperId, userId, userName, userCode);
            if (existingRecord != null && "in_progress".equals(existingRecord.getStatus())) {
                response.put("code", 200);
                response.put("data", existingRecord.getId());
                response.put("message", "继续考试");
                return ResponseEntity.ok(response);
            }
            if (existingRecord != null && "completed".equals(existingRecord.getStatus())) {
                response.put("code", 400);
                response.put("message", "您已参加过该考试");
                return ResponseEntity.ok(response);
            }

            ExamRecord record = new ExamRecord();
            record.setPaperId(paperId);
            record.setPaperTitle(paper.getTitle());
            record.setUserId(userId);
            record.setUserName(userName);
            record.setUserCode(userCode);
            record.setStatus("in_progress");
            record.setStartTime(now());
            Integer recordId = examRepository.addRecordAndGetId(record);
            examRepository.initPracticalForRecord(recordId, paperId);

            response.put("code", 200);
            response.put("data", recordId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/record/submit")
    public ResponseEntity<?> submitExam(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer recordId = Integer.parseInt(params.get("recordId").toString());
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> answers = (List<Map<String, Object>>) params.get("answers");
            ExamRecord record = examRepository.getRecordById(recordId);
            if (record == null) {
                response.put("code", 400);
                response.put("message", "考试记录不存在");
                return ResponseEntity.ok(response);
            }
            if (!"in_progress".equals(record.getStatus())) {
                response.put("code", 400);
                response.put("message", "该考试已经提交");
                return ResponseEntity.ok(response);
            }

            int totalScore = 0;
            examRepository.deletePracticalAnswers(recordId);
            List<ExamPractical> practicals = examRepository.listPracticalByRecord(recordId);
            for (ExamPractical practical : practicals) {
                if (!"completed".equals(practical.getStatus())) {
                    response.put("code", 400);
                    response.put("message", "还有实操题未完成");
                    return ResponseEntity.ok(response);
                }
                totalScore += practical.getScore() == null ? 0 : practical.getScore();
            }
            if (answers != null) {
                for (Map<String, Object> ans : answers) {
                    Integer questionId = Integer.parseInt(ans.get("questionId").toString());
                    String userAnswer = ans.get("userAnswer") == null ? "" : ans.get("userAnswer").toString();

                    if (!examRepository.isQuestionInPaper(record.getPaperId(), questionId)) {
                        continue;
                    }
                    ExamQuestion q = examRepository.getQuestionById(questionId);
                    if (q == null) continue;
                    String questionType = q.getType();
                    if ("practical".equals(questionType)) {
                        // 实操题只由考官评分，不能作为普通客观题再次写入答案表或计分
                        continue;
                    }

                    ExamAnswer answer = new ExamAnswer();
                    answer.setRecordId(recordId);
                    answer.setQuestionId(questionId);
                    answer.setQuestionType(questionType);
                    answer.setUserAnswer(userAnswer);
                    answer.setCorrectAnswer(q.getAnswer());

                    int score = 0;
                    Integer isCorrect = null;
                    if ("essay".equals(questionType)) {
                        isCorrect = null;
                        score = 0;
                    } else {
                        String correct = normalizeAnswer(q.getType(), q.getAnswer());
                        String submitted = normalizeAnswer(q.getType(), userAnswer);
                        if (correct != null && correct.equalsIgnoreCase(submitted)) {
                            isCorrect = 1;
                            score = q.getScore() == null ? 10 : q.getScore();
                        } else {
                            isCorrect = 0;
                            score = 0;
                        }
                    }
                    answer.setIsCorrect(isCorrect);
                    answer.setScore(score);
                    examRepository.addAnswer(answer);
                    totalScore += score;
                }
            }

            int durationUsed = 0;
            try {
                durationUsed = (int) Math.max(0, Duration.between(
                        LocalDateTime.parse(record.getStartTime(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                        LocalDateTime.now()).getSeconds());
            } catch (Exception ignored) {
            }
            examRepository.completeRecord(recordId, totalScore, now(), durationUsed);
            response.put("code", 200);
            response.put("message", "交卷成功");
            response.put("data", totalScore);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/record/list")
    public ResponseEntity<?> listRecords(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer paperId = params.get("paperId") == null ? null : Integer.parseInt(params.get("paperId").toString());
            String userName = (String) params.get("userName");
            Integer pageNum = params.get("pageNum") == null ? 1 : Integer.parseInt(params.get("pageNum").toString());
            Integer pageSize = params.get("pageSize") == null ? 20 : Integer.parseInt(params.get("pageSize").toString());

            List<ExamRecord> list = examRepository.listRecords(paperId, userName, pageNum, pageSize);
            int count = examRepository.countRecords(paperId, userName);

            response.put("code", 200);
            response.put("data", list);
            response.put("count", count);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/record/my")
    public ResponseEntity<?> myRecords(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer userId = params.get("userId") == null ? null : Integer.parseInt(params.get("userId").toString());
            String userName = (String) params.get("userName");
            List<ExamRecord> list = examRepository.getUserRecords(userId, userName);
            response.put("code", 200);
            response.put("data", list);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/record/detail")
    public ResponseEntity<?> recordDetail(@RequestBody Map<String, Integer> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer recordId = params.get("id");
            ExamRecord record = examRepository.getRecordById(recordId);
            List<Map<String, Object>> answers = examRepository.listAnswersByRecord(recordId);

            Map<String, Object> data = new HashMap<>();
            data.put("record", record);
            data.put("answers", answers);
            data.put("practicals", examRepository.listPracticalByRecord(recordId));

            response.put("code", 200);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/record/practical/status")
    public ResponseEntity<?> practicalStatus(@RequestBody Map<String, Integer> params) {
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", examRepository.listPracticalByRecord(params.get("recordId")));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/record/gradeEssay")
    public ResponseEntity<?> gradeEssay(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer answerId = Integer.parseInt(params.get("answerId").toString());
            Integer recordId = Integer.parseInt(params.get("recordId").toString());
            Integer score = Integer.parseInt(params.get("score").toString());

            Map<String, Object> answer = examRepository.getAnswerByIdAndRecord(answerId, recordId);
            if (answer == null || !"essay".equals(answer.get("type"))) {
                response.put("code", 400);
                response.put("message", "作文答案不存在");
                return ResponseEntity.ok(response);
            }
            Integer maxScore = answer.get("question_score") == null ? 100 :
                    ((Number) answer.get("question_score")).intValue();
            if (score < 0 || score > maxScore) {
                response.put("code", 400);
                response.put("message", "评分超出题目分值范围");
                return ResponseEntity.ok(response);
            }
            examRepository.updateAnswerScore(answerId, score);
            int totalScore = examRepository.sumAllRecordScore(recordId);
            examRepository.updateRecordScore(recordId, totalScore, null, null);

            response.put("code", 200);
            response.put("message", "评分成功");
            response.put("data", totalScore);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    private String normalizeAnswer(String type, String answer) {
        if (answer == null) return null;
        String value = answer.trim();
        if ("multiple".equals(type)) {
            char[] chars = value.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "").toCharArray();
            Arrays.sort(chars);
            return new String(chars);
        }
        return value;
    }

    @PostMapping("/examiner/login")
    public ResponseEntity<?> examinerLogin(@RequestBody Map<String, String> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            ExamUser user = examRepository.examinerLogin(params.get("name"), params.get("password"));
            if (user == null) {
                response.put("code", 400);
                response.put("message", "考官账号或密码错误");
            } else {
                response.put("code", 200);
                response.put("data", user);
            }
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/account/list")
    public ResponseEntity<?> listExaminerAccounts() {
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", examRepository.listExaminers());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/account/add")
    public ResponseEntity<?> addExaminerAccount(@RequestBody Map<String, String> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            ExamUser user = new ExamUser();
            user.setName(params.get("name"));
            user.setCode(params.get("code"));
            user.setPassword(params.get("password"));
            user.setType("examiner");
            Integer examinerScore = parseInteger(params.get("examinerScore") == null
                    ? params.get("score") : params.get("examinerScore"));
            if (examinerScore != null && (examinerScore < 0 || examinerScore > 10)) {
                response.put("code", 400);
                response.put("message", "考官分数必须在0到10之间");
                return ResponseEntity.ok(response);
            }
            user.setExaminerScore(examinerScore);
            examRepository.addUser(user);
            response.put("code", 200);
            response.put("message", "考官账号已添加");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/account/update")
    public ResponseEntity<?> updateExaminerAccount(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer id = Integer.parseInt(params.get("id").toString());
            Integer examinerScore = parseInteger(params.get("examinerScore") == null
                    ? params.get("score") : params.get("examinerScore"));
            if (examinerScore != null && (examinerScore < 0 || examinerScore > 10)) {
                response.put("code", 400);
                response.put("message", "考官分数必须在0到10之间");
                return ResponseEntity.ok(response);
            }
            int rows = examRepository.updateExaminer(id, (String) params.get("name"),
                    (String) params.get("code"), (String) params.get("password"), examinerScore);
            response.put("code", rows > 0 ? 200 : 400);
            response.put("message", rows > 0 ? "考官账号已更新" : "考官账号不存在");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/account/delete")
    public ResponseEntity<?> deleteExaminerAccount(@RequestBody Map<String, Integer> params) {
        Map<String, Object> response = new HashMap<>();
        int rows = examRepository.deleteExaminer(params.get("id"));
        response.put("code", rows > 0 ? 200 : 400);
        response.put("message", rows > 0 ? "考官账号已删除" : "考官账号不存在");
        return ResponseEntity.ok(response);
    }

    /** 管理员扣减考官分数；考官分数为 10 分制，最低扣至 0。 */
    @PostMapping({"/account/deductScore", "/examiner/account/deductScore"})
    public ResponseEntity<?> deductExaminerScore(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer id = parseInteger(params.get("id"));
            Integer deductScore = parseInteger(params.get("deductScore") == null
                    ? (params.get("scoreDeduct") == null ? params.get("score") : params.get("scoreDeduct"))
                    : params.get("deductScore"));
            if (id == null || deductScore == null || deductScore < 1 || deductScore > 10) {
                response.put("code", 400);
                response.put("message", "扣分值必须为1到10的整数");
                return ResponseEntity.ok(response);
            }
            ExamUser examiner = examRepository.getUserById(id);
            if (examiner == null || !"examiner".equals(examiner.getType())) {
                response.put("code", 400);
                response.put("message", "考官账号不存在");
                return ResponseEntity.ok(response);
            }
            int currentScore = examiner.getExaminerScore() == null ? 10 : examiner.getExaminerScore();
            if (deductScore > currentScore) {
                response.put("code", 400);
                response.put("message", "扣分不能超过考官当前分数 " + currentScore);
                return ResponseEntity.ok(response);
            }
            int rows = examRepository.deductExaminerScore(id, deductScore);
            if (rows <= 0) {
                response.put("code", 400);
                response.put("message", "考官账号不存在");
                return ResponseEntity.ok(response);
            }
            response.put("code", 200);
            response.put("data", examRepository.getUserById(id));
            response.put("message", "考官分数已扣减");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/papers")
    public ResponseEntity<?> examinerPapers() {
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", examRepository.listPublishedPapers());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/records")
    public ResponseEntity<?> examinerRecords(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        Integer paperId = Integer.parseInt(params.get("paperId").toString());
        response.put("code", 200);
        response.put("data", examRepository.listExaminerRecords(paperId));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/practical/detail")
    public ResponseEntity<?> examinerPracticalDetail(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer recordId = Integer.parseInt(params.get("recordId").toString());
            response.put("code", 200);
            response.put("data", examRepository.listPracticalByRecord(recordId));
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "加载实操题失败：" + e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/practical/complete")
    public ResponseEntity<?> completePractical(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer practicalId = Integer.parseInt(params.get("practicalId").toString());
            Integer examinerId = params.get("examinerId") == null ? null : Integer.parseInt(params.get("examinerId").toString());
            Integer score = Integer.parseInt(params.get("score").toString());
            ExamPractical practical = examRepository.getPracticalById(practicalId);
            if (practical == null) {
                response.put("code", 400);
                response.put("message", "实操题记录不存在");
                return ResponseEntity.ok(response);
            }
            int maxScore = practical.getQuestionScore() == null ? 100 : practical.getQuestionScore();
            if (score < 0 || score > maxScore) {
                response.put("code", 400);
                response.put("message", "分数超出实操题分值范围");
                return ResponseEntity.ok(response);
            }
            examRepository.completePractical(practicalId, examinerId, score,
                    (String) params.get("photos"), (String) params.get("remark"));
            if (examinerId != null) {
                examRepository.assignExaminerToRecord(practicalId, examinerId);
            }
            response.put("code", 200);
            response.put("message", "实操题已完成");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/practical/score")
    public ResponseEntity<?> updatePracticalScore(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer practicalId = Integer.parseInt(params.get("practicalId").toString());
            Integer score = Integer.parseInt(params.get("score").toString());
            ExamPractical practical = examRepository.getPracticalById(practicalId);
            if (practical == null || score < 0 || score > (practical.getQuestionScore() == null ? 100 : practical.getQuestionScore())) {
                response.put("code", 400);
                response.put("message", "分数无效");
                return ResponseEntity.ok(response);
            }
            examRepository.updatePracticalScore(practicalId, score);
            if (practical.getRecordId() != null) {
                examRepository.updateRecordScore(practical.getRecordId(),
                        examRepository.sumAllRecordScore(practical.getRecordId()), null, null);
            }
            response.put("code", 200);
            response.put("message", "分数已更新");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    // ==================== 账号管理（原考官账号 -> 账号管理） ====================

    @PostMapping("/account/list")
    public ResponseEntity<?> listAccounts(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String keyword = (String) params.get("keyword");
            Integer pageNum = params.get("pageNum") == null ? 1 : Integer.parseInt(params.get("pageNum").toString());
            Integer pageSize = params.get("pageSize") == null ? 20 : Integer.parseInt(params.get("pageSize").toString());
            List<ExamUser> list = examRepository.listAccounts(keyword, pageNum, pageSize);
            int count = examRepository.countAccounts(keyword);
            response.put("code", 200);
            response.put("data", list);
            response.put("count", count);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/account/add")
    public ResponseEntity<?> addAccount(@RequestBody Map<String, String> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String name = params.get("name");
            if (name == null || name.trim().isEmpty()) {
                response.put("code", 400);
                response.put("message", "姓名不能为空");
                return ResponseEntity.ok(response);
            }
            ExamUser user = new ExamUser();
            user.setName(name.trim());
            user.setCode(params.get("code"));
            user.setType(params.get("type") == null || params.get("type").trim().isEmpty() ? "student" : params.get("type").trim());
            user.setPassword(params.get("password"));
            user.setIdentity(params.get("identity"));
            Integer examinerScore = parseInteger(params.get("examinerScore") == null
                    ? params.get("score") : params.get("examinerScore"));
            if ("examiner".equals(user.getType()) && examinerScore != null &&
                    (examinerScore < 0 || examinerScore > 10)) {
                response.put("code", 400);
                response.put("message", "考官分数必须在0到10之间");
                return ResponseEntity.ok(response);
            }
            if ("examiner".equals(user.getType())) user.setExaminerScore(examinerScore);
            examRepository.addAccount(user);
            response.put("code", 200);
            response.put("message", "账号已添加");
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/account/update")
    public ResponseEntity<?> updateAccount(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer id = Integer.parseInt(params.get("id").toString());
            String type = (String) params.get("type");
            Integer examinerScore = parseInteger(params.get("examinerScore") == null
                    ? params.get("score") : params.get("examinerScore"));
            if ("examiner".equals(type) && examinerScore != null &&
                    (examinerScore < 0 || examinerScore > 10)) {
                response.put("code", 400);
                response.put("message", "考官分数必须在0到10之间");
                return ResponseEntity.ok(response);
            }
            int rows = examRepository.updateAccount(id, (String) params.get("name"),
                    (String) params.get("code"), (String) params.get("password"),
                    type, (String) params.get("identity"), examinerScore);
            response.put("code", rows > 0 ? 200 : 400);
            response.put("message", rows > 0 ? "账号已更新" : "账号不存在");
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/account/delete")
    public ResponseEntity<?> deleteAccount(@RequestBody Map<String, Integer> params) {
        Map<String, Object> response = new HashMap<>();
        int rows = examRepository.deleteAccount(params.get("id"));
        response.put("code", rows > 0 ? 200 : 400);
        response.put("message", rows > 0 ? "账号已删除" : "账号不存在");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/account/batchAdd")
    public ResponseEntity<?> batchAddAccounts(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            @SuppressWarnings("unchecked")
            List<String> names = (List<String>) params.get("names");
            if (names == null || names.isEmpty()) {
                response.put("code", 400);
                response.put("message", "导入数据为空");
                return ResponseEntity.ok(response);
            }
            int count = 0;
            for (String name : names) {
                if (name == null || name.trim().isEmpty()) continue;
                // 跳过已存在的同名账号
                if (examRepository.getUserByName(name.trim()) != null) continue;
                ExamUser user = new ExamUser();
                user.setName(name.trim());
                user.setCode("");
                user.setType("student");
                user.setPassword("");
                user.setIdentity("");
                user.setCreateTime(now());
                examRepository.addAccount(user);
                count++;
            }
            response.put("code", 200);
            response.put("message", "成功导入 " + count + " 个账号");
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    // ==================== 证书编码库 ====================

    @PostMapping("/cert/generate")
    public ResponseEntity<?> generateCert(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer userId = params.get("userId") == null ? null : Integer.parseInt(params.get("userId").toString());
            String userName = (String) params.get("userName");
            Integer paperId = Integer.parseInt(params.get("paperId").toString());
            if (userName == null || userName.trim().isEmpty()) {
                response.put("code", 400);
                response.put("message", "考生信息不能为空");
                return ResponseEntity.ok(response);
            }
            userName = userName.trim();

            // 一人一场考试只对应一个证书编码：已存在则直接返回，不重复生成
            ExamCertificate exist = examRepository.getCertByUserPaper(userId, userName, paperId);
            if (exist != null) {
                Map<String, Object> data = new HashMap<>();
                data.put("certCode", exist.getCertCode());
                data.put("createTime", exist.getCreateTime());
                data.put("status", exist.getStatus());
                data.put("certificateScore", exist.getCertificateScore() == null ? 10 : exist.getCertificateScore());
                data.put("reused", true);
                response.put("code", 200);
                response.put("data", data);
                response.put("message", "已存在该考试的证书编码，无需重复生成");
                return ResponseEntity.ok(response);
            }

            ExamPaper paper = examRepository.getPaperById(paperId);
            String paperTitle = paper == null ? "" : paper.getTitle();
            String certCode = genCertCode();
            ExamCertificate cert = new ExamCertificate();
            cert.setCertCode(certCode);
            cert.setUserId(userId);
            cert.setUserName(userName);
            cert.setPaperId(paperId);
            cert.setPaperTitle(paperTitle);
            cert.setCertificateScore(10);
            cert.setCreateTime(now());
            examRepository.addCertAndGetId(cert);

            Map<String, Object> data = new HashMap<>();
            data.put("certCode", certCode);
            data.put("createTime", cert.getCreateTime());
            data.put("status", 1);
            data.put("certificateScore", 10);
            data.put("reused", false);
            response.put("code", 200);
            response.put("data", data);
            response.put("message", "证书编码生成成功");
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    /** 考官按员工姓名查询证书（可返回同名员工的多场考试证书）。 */
    @PostMapping({"/examiner/cert/search", "/cert/search"})
    public ResponseEntity<?> searchCertificatesForExaminer(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String userName = params.get("userName") == null ? "" : params.get("userName").toString().trim();
            if (userName.isEmpty()) {
                response.put("code", 400);
                response.put("message", "员工姓名不能为空");
                return ResponseEntity.ok(response);
            }
            response.put("code", 200);
            response.put("data", examRepository.listCertsByUserName(userName));
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    /** 考官扣减证书分数，分数最低为 0。 */
    @PostMapping({"/examiner/cert/deduct", "/cert/deduct"})
    public ResponseEntity<?> deductCertificateScore(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer id = parseInteger(params.get("id"));
            Integer deductScore = parseInteger(params.get("deductScore") == null
                    ? params.get("score") : params.get("deductScore"));
            if (id == null || deductScore == null || deductScore < 1 || deductScore > 10) {
                response.put("code", 400);
                response.put("message", "扣分值必须为1到10的整数");
                return ResponseEntity.ok(response);
            }
            ExamCertificate cert = examRepository.getCertById(id);
            if (cert == null || cert.getStatus() == null || cert.getStatus() == 0) {
                response.put("code", 400);
                response.put("message", "证书不存在或已注销");
                return ResponseEntity.ok(response);
            }
            int currentScore = cert.getCertificateScore() == null ? 10 : cert.getCertificateScore();
            if (deductScore > currentScore) {
                response.put("code", 400);
                response.put("message", "扣分不能超过当前证书分数 " + currentScore);
                return ResponseEntity.ok(response);
            }
            int rows = examRepository.deductCertificateScore(id, deductScore);
            if (rows <= 0) {
                response.put("code", 400);
                response.put("message", "证书分数扣减失败");
                return ResponseEntity.ok(response);
            }
            response.put("code", 200);
            response.put("data", examRepository.getCertById(id));
            response.put("message", "证书分数已扣减");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/cert/get")
    public ResponseEntity<?> getCert(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer userId = params.get("userId") == null ? null : Integer.parseInt(params.get("userId").toString());
            String userName = (String) params.get("userName");
            Integer paperId = Integer.parseInt(params.get("paperId").toString());
            ExamCertificate cert = examRepository.getCertByUserPaper(userId, userName, paperId);
            response.put("code", 200);
            response.put("data", cert == null ? null : cert);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/cert/list")
    public ResponseEntity<?> listCerts(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String keyword = (String) params.get("keyword");
            Integer status = params.get("status") == null ? null : Integer.parseInt(params.get("status").toString());
            Integer usedToday = params.get("usedToday") == null ? null : Integer.parseInt(params.get("usedToday").toString());
            Integer pageNum = params.get("pageNum") == null ? 1 : Integer.parseInt(params.get("pageNum").toString());
            Integer pageSize = params.get("pageSize") == null ? 20 : Integer.parseInt(params.get("pageSize").toString());
            List<ExamCertificate> list = examRepository.listCerts(keyword, status, usedToday, pageNum, pageSize);
            int count = examRepository.countCerts(keyword, status, usedToday);
            int usedCount = examRepository.countCertsUsedToday();
            int totalCount = examRepository.countCertsTotal();
            response.put("code", 200);
            response.put("data", list);
            response.put("count", count);
            response.put("usedCount", usedCount);
            response.put("totalCount", totalCount);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/cert/revoke")
    public ResponseEntity<?> revokeCert(@RequestBody Map<String, Integer> params) {
        Map<String, Object> response = new HashMap<>();
        int rows = examRepository.updateCertStatus(params.get("id"), 0);
        response.put("code", rows > 0 ? 200 : 400);
        response.put("message", rows > 0 ? "证书已注销" : "证书不存在");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/cert/enable")
    public ResponseEntity<?> enableCert(@RequestBody Map<String, Integer> params) {
        Map<String, Object> response = new HashMap<>();
        int rows = examRepository.updateCertStatus(params.get("id"), 1);
        response.put("code", rows > 0 ? 200 : 400);
        response.put("message", rows > 0 ? "证书已启用" : "证书不存在");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/cert/markUsed")
    public ResponseEntity<?> markCertUsed(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            int rows;
            if (params.get("id") != null) {
                rows = examRepository.markCertUsed(Integer.parseInt(params.get("id").toString()));
            } else {
                ExamCertificate cert = examRepository.getCertByCode((String) params.get("certCode"));
                rows = cert == null ? 0 : examRepository.markCertUsed(cert.getId());
            }
            response.put("code", rows > 0 ? 200 : 400);
            response.put("message", rows > 0 ? "已标记今日使用" : "证书不存在或证书分数已为 0");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/cert/suspend")
    public ResponseEntity<?> suspendCert(@RequestBody Map<String, Integer> params) {
        Map<String, Object> response = new HashMap<>();
        int rows = examRepository.updateCertStatus(params.get("id"), 2);
        response.put("code", rows > 0 ? 200 : 400);
        response.put("message", rows > 0 ? "证书已停用" : "证书不存在");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/cert/unlock")
    public ResponseEntity<?> unlockCert(@RequestBody Map<String, String> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String certCode = params.get("certCode");
            if (certCode == null || certCode.trim().isEmpty()) {
                response.put("code", 400);
                response.put("message", "证书编码不能为空");
                return ResponseEntity.ok(response);
            }
            certCode = certCode.trim();
            ExamCertificate cert = examRepository.getCertByCode(certCode);
            if (cert == null) {
                response.put("code", 400);
                response.put("message", "证书编码不存在");
                return ResponseEntity.ok(response);
            }
            if (cert.getStatus() == 0) {
                response.put("code", 400);
                response.put("message", "证书已注销，无法使用");
                return ResponseEntity.ok(response);
            }
            if (cert.getStatus() != 1) {
                response.put("code", 400);
                response.put("message", "证书已被停用，请联系管理员启用");
                return ResponseEntity.ok(response);
            }
            int certificateScore = cert.getCertificateScore() == null ? 10 : cert.getCertificateScore();
            if (certificateScore <= 0) {
                response.put("code", 400);
                response.put("message", "证书分数已为 0，无法使用");
                return ResponseEntity.ok(response);
            }
            if (cert.getUsedToday() == 1) {
                response.put("code", 400);
                response.put("message", "该证书今日已使用，无法重复解锁");
                return ResponseEntity.ok(response);
            }
            int rows = examRepository.markCertUsed(cert.getId());
            if (rows <= 0) {
                response.put("code", 400);
                response.put("message", "证书分数已为 0，无法使用");
                return ResponseEntity.ok(response);
            }
            response.put("code", 200);
            response.put("message", "解锁成功");
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    private String genCertCode() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMdd"));
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        java.util.Random r = new java.util.Random();
        String code;
        do {
            StringBuilder sb = new StringBuilder("CA-").append(date).append("-");
            for (int i = 0; i < 4; i++) {
                sb.append(chars.charAt(r.nextInt(chars.length())));
            }
            code = sb.toString();
        } while (examRepository.getCertByCode(code) != null);
        return code;
    }
}
