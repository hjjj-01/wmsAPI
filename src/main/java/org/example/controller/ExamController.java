package org.example.controller;

import org.example.model.*;
import org.example.repository.ExamRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
                ExamUser user = examRepository.getUserByNameCode(name, code);
                if (user == null) {
                    ExamUser newUser = new ExamUser();
                    newUser.setName(name);
                    newUser.setCode(code);
                    newUser.setType("student");
                    examRepository.addUser(newUser);
                    user = examRepository.getUserByNameCode(name, code);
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
            paper.setStatus(0);
            examRepository.addPaper(paper);
            Integer paperId = examRepository.getLastInsertId();

            @SuppressWarnings("unchecked")
            List<Integer> questionIds = (List<Integer>) params.get("questionIds");
            if (questionIds != null && !questionIds.isEmpty()) {
                List<ExamQuestion> questions = examRepository.getQuestionsByIds(questionIds);
                int order = 1;
                int totalScore = 0;
                for (Integer qid : questionIds) {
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
                examRepository.updatePaperQuestionCount(paperId, questionIds.size());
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
            paper.setStatus(0);
            examRepository.addPaper(paper);
            Integer paperId = examRepository.getLastInsertId();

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
                            examRepository.addPaperQuestion(paperId, q.getId(), order++, q.getScore());
                            totalScore += q.getScore();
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

            ExamRecord record = new ExamRecord();
            record.setPaperId(paperId);
            record.setPaperTitle(paper.getTitle());
            record.setUserId(userId);
            record.setUserName(userName);
            record.setUserCode(userCode);
            record.setStatus("in_progress");
            record.setStartTime(now());
            examRepository.addRecord(record);
            Integer recordId = examRepository.getLastRecordId();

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

            int totalScore = 0;
            if (answers != null) {
                for (Map<String, Object> ans : answers) {
                    Integer questionId = Integer.parseInt(ans.get("questionId").toString());
                    String userAnswer = ans.get("userAnswer") == null ? "" : ans.get("userAnswer").toString();
                    String questionType = (String) ans.get("questionType");

                    ExamQuestion q = examRepository.getQuestionById(questionId);
                    if (q == null) continue;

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
                        String correct = q.getAnswer();
                        if (correct != null && correct.equalsIgnoreCase(userAnswer.trim())) {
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

            examRepository.updateRecordScore(recordId, totalScore, now(), null);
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

    @PostMapping("/record/gradeEssay")
    public ResponseEntity<?> gradeEssay(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer answerId = Integer.parseInt(params.get("answerId").toString());
            Integer recordId = Integer.parseInt(params.get("recordId").toString());
            Integer score = Integer.parseInt(params.get("score").toString());

            examRepository.updateAnswerScore(answerId, score);
            int totalScore = examRepository.sumRecordScore(recordId);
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
}
