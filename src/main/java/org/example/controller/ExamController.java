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

@RestController
@RequestMapping("/api/exam")
public class ExamController {
    @Autowired
    private ExamRepository examRepository;

    private String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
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
                ExamUser user = examRepository.login(name, code);
                if (user == null) {
                    ExamUser newUser = new ExamUser();
                    newUser.setName(name);
                    newUser.setCode(code);
                    newUser.setType("student");
                    examRepository.addUser(newUser);
                    user = examRepository.login(name, code);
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
            int rows = examRepository.updateExaminer(id, (String) params.get("name"),
                    (String) params.get("code"), (String) params.get("password"));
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
}
