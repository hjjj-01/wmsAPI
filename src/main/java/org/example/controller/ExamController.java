package org.example.controller;

import org.example.model.*;
import org.example.repository.ExamRepository;
import org.example.service.ExamAiGradingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
    private static final Logger examAiLog = LoggerFactory.getLogger("org.example.exam.ai");

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private ExamAiGradingService examAiGradingService;

    private String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    private Integer parseInteger(Object value) {
        if (value == null || value.toString().trim().isEmpty()) return null;
        return Integer.parseInt(value.toString().trim());
    }

    /** 仓库参数统一解析。考试业务必须携带 1=普达、2=好春、3=雅艺。 */
    private Integer warehouseId(Map<?, ?> params) {
        if (params == null) return null;
        Object value = params.get("warehouseId");
        return parseInteger(value);
    }

    private boolean validWarehouseId(Integer id) { return id != null && id >= 1 && id <= 3; }

    private ResponseEntity<?> warehouseRequired(Map<String, Object> response, Integer id) {
        response.put("code", 400);
        response.put("message", "请选择有效仓库");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/warehouse/list")
    /** 查询考试模块仓库列表。 */
    public ResponseEntity<?> listWarehouses() {
        Map<String,Object> response=new HashMap<>();
        try { response.put("code",200); response.put("data",examRepository.listWarehouses()); }
        catch(Exception e) { response.put("code",500); response.put("message",e.getMessage()); }
        return ResponseEntity.ok(response);
    }

    // ==================== 登录 ====================

    @PostMapping("/login")
    /**
     * POST /api/exam/login：登录考试系统，支持考生和管理员账号。
     * 考生必须选择仓库；管理员账号全局，但返回所选仓库作为当前操作上下文。
     */
    public ResponseEntity<?> login(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String name = params.get("name") == null ? "" : params.get("name").toString().trim();
            if (name.isEmpty()) { response.put("code",400); response.put("message","姓名不能为空"); return ResponseEntity.ok(response); }
            String code = params.get("code") == null ? "" : params.get("code").toString().trim();
            String type = params.get("type") == null ? "student" : params.get("type").toString();
            Integer selectedWarehouse = warehouseId(params);
            if (!"admin".equals(type) && !validWarehouseId(selectedWarehouse)) return warehouseRequired(response,selectedWarehouse);
            ExamUser user;
            if ("admin".equals(type)) {
                String password = params.get("password") == null ? "" : params.get("password").toString();
                user = examRepository.adminLogin(name,password,selectedWarehouse);
            } else {
                user = examRepository.getUserByName(name,selectedWarehouse);
            }
            if (user == null) { response.put("code",400); response.put("message","admin".equals(type)?"账号或密码错误":"账号不存在，请联系管理员开通"); return ResponseEntity.ok(response); }
            if (selectedWarehouse != null) user.setWarehouseId(selectedWarehouse);
            response.put("code",200); response.put("data",user); response.put("message","登录成功");
            return ResponseEntity.ok(response);
        } catch(Exception e) { e.printStackTrace(); response.put("code",500); response.put("message",e.getMessage()); return ResponseEntity.ok(response); }
    }

    // ==================== 题库管理 ====================

    @PostMapping("/question/add")
    /**
     * POST /api/exam/question/add：新增考试题目。
     */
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
    /**
     * POST /api/exam/question/update：修改考试题目。
     */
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
    /**
     * POST /api/exam/question/delete：删除指定考试题目。
     */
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
    /**
     * POST /api/exam/question/list：按条件分页查询题库。
     */
    public ResponseEntity<?> listQuestions(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String type = (String) params.get("type");
            String keyword = (String) params.get("keyword");
            String department = params.get("department") == null ? null : params.get("department").toString().trim();
            Integer pageNum = params.get("pageNum") == null ? 1 : Integer.parseInt(params.get("pageNum").toString());
            Integer pageSize = params.get("pageSize") == null ? 20 : Integer.parseInt(params.get("pageSize").toString());

            List<ExamQuestion> list = examRepository.listQuestions(type, keyword, department, pageNum, pageSize);
            int count = examRepository.countQuestions(type, keyword, department);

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
    /**
     * POST /api/exam/question/detail：查询单道题目的详情。
     */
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
    /**
     * POST /api/exam/question/batchAdd：批量导入考试题目。
     */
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
    /**
     * POST /api/exam/paper/add：按指定题目创建试卷。
     */
    public ResponseEntity<?> addPaper(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            ExamPaper paper = new ExamPaper();
            paper.setTitle((String) params.get("title"));
            paper.setDuration(params.get("duration") == null ? 60 : Integer.parseInt(params.get("duration").toString()));
            paper.setTotalScore(params.get("totalScore") == null ? 100 : Integer.parseInt(params.get("totalScore").toString()));
            paper.setPassScore(params.get("passScore") == null ? 60 : Integer.parseInt(params.get("passScore").toString()));
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            paper.setWarehouseId(warehouseId);
            String department = params.get("department") == null ? null : params.get("department").toString().trim();
            paper.setDepartment(department == null || department.isEmpty()
                    ? ExamRepository.DEFAULT_DEPARTMENT : department);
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
    /**
     * POST /api/exam/paper/random：按题型数量随机组卷。
     */
    public ResponseEntity<?> createRandomPaper(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            ExamPaper paper = new ExamPaper();
            paper.setTitle((String) params.get("title"));
            paper.setDuration(params.get("duration") == null ? 60 : Integer.parseInt(params.get("duration").toString()));
            paper.setTotalScore(100);
            paper.setPassScore(params.get("passScore") == null ? 60 : Integer.parseInt(params.get("passScore").toString()));
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            paper.setWarehouseId(warehouseId);
            String department = params.get("department") == null ? null : params.get("department").toString().trim();
            paper.setDepartment(department == null || department.isEmpty()
                    ? ExamRepository.DEFAULT_DEPARTMENT : department);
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
                        List<ExamQuestion> questions = examRepository.getRandomQuestions(type, paper.getDepartment(), num);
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
    /**
     * POST /api/exam/paper/update：修改试卷基本信息。
     */
    public ResponseEntity<?> updatePaper(@RequestBody ExamPaper paper) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer warehouseId = paper.getWarehouseId();
            if (!validWarehouseId(warehouseId) || examRepository.getPaperById(paper.getId(), warehouseId) == null) return warehouseRequired(response, warehouseId);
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
    /**
     * POST /api/exam/paper/delete：删除指定试卷。
     */
    public ResponseEntity<?> deletePaper(@RequestBody Map<String, Integer> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            examRepository.deletePaper(params.get("id"), warehouseId);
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
    /**
     * POST /api/exam/paper/list：按状态分页查询试卷。
     */
    public ResponseEntity<?> listPapers(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer status = params.get("status") == null ? null : Integer.parseInt(params.get("status").toString());
            Integer pageNum = params.get("pageNum") == null ? 1 : Integer.parseInt(params.get("pageNum").toString());
            Integer pageSize = params.get("pageSize") == null ? 20 : Integer.parseInt(params.get("pageSize").toString());

            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            String department = params.get("department") == null ? null : params.get("department").toString().trim();
            List<ExamPaper> list = examRepository.listPapers(status, pageNum, pageSize, warehouseId, department);
            int count = examRepository.countPapers(status, warehouseId);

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
    /**
     * POST /api/exam/paper/detail：查询试卷及其题目明细。
     */
    public ResponseEntity<?> paperDetail(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer paperId = parseInteger(params.get("id"));
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            ExamPaper paper = examRepository.getPaperById(paperId, warehouseId);
            if (paper == null) { response.put("code",400); response.put("message","考试不存在"); return ResponseEntity.ok(response); }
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
    /**
     * POST /api/exam/paper/publish：发布或撤回试卷。
     */
    public ResponseEntity<?> publishPaper(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer id = Integer.parseInt(params.get("id").toString());
            Integer status = Integer.parseInt(params.get("status").toString());
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId) || examRepository.getPaperById(id, warehouseId) == null) return warehouseRequired(response, warehouseId);
            ExamPaper paper = new ExamPaper();
            paper.setWarehouseId(warehouseId);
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
    /**
     * POST /api/exam/record/start：创建或继续考生考试记录。
     */
    public ResponseEntity<?> startExam(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer paperId = Integer.parseInt(params.get("paperId").toString());
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            String userName = (String) params.get("userName");
            String userCode = (String) params.get("userCode");
            Integer userId = params.get("userId") == null ? null : Integer.parseInt(params.get("userId").toString());

            ExamPaper paper = examRepository.getPaperById(paperId, warehouseId);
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
            ExamRecord existingRecord = examRepository.getUserPaperRecord(paperId, userId, userName, userCode, warehouseId);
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
            record.setWarehouseId(warehouseId);
            record.setPaperTitle(paper.getTitle());
            record.setUserId(userId);
            record.setUserName(userName);
            record.setUserCode(userCode);
            record.setStatus("in_progress");
            record.setStartTime(now());
            Integer recordId = examRepository.addRecordAndGetId(record);
            examRepository.initPracticalForRecord(recordId, paperId, warehouseId);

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
    /**
     * POST /api/exam/record/submit：提交考试答案并完成自动计分。
     * 通过状态抢占（in_progress -> submitting）保证幂等：重复或并发交卷不会重复写入答案。
     */
    public ResponseEntity<?> submitExam(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        Integer recordId = null;
        Integer warehouseId = null;
        boolean claimed = false;
        try {
            recordId = Integer.parseInt(params.get("recordId").toString());
            warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> answers = (List<Map<String, Object>>) params.get("answers");
            ExamRecord record = examRepository.getRecordById(recordId, warehouseId);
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

            // 幂等抢占：并发/重发的第二次交卷会在这里被拦掉，避免同一批答案写入两遍。
            if (examRepository.claimSubmit(recordId, warehouseId) == 0) {
                response.put("code", 400);
                response.put("message", "该考试已提交，请勿重复交卷");
                return ResponseEntity.ok(response);
            }
            claimed = true;

            // 一次性取整张试卷的题目，替换原先“每题两次查询”的写法。
            Map<Integer, ExamQuestion> paperQuestions = examRepository.getPaperQuestionMap(record.getPaperId());

            List<ExamAnswer> answerList = new ArrayList<>();
            Map<ExamAnswer, java.util.concurrent.CompletableFuture<ExamAiGradingService.GradeResult>> essayFutures
                    = new LinkedHashMap<>();
            int totalScore = 0;
            // 实操题改为线下考核，交卷时不再要求系统内完成实操题；实操分由后台另行录入。
            if (answers != null) {
                for (Map<String, Object> ans : answers) {
                    Integer questionId = Integer.parseInt(ans.get("questionId").toString());
                    String userAnswer = ans.get("userAnswer") == null ? "" : ans.get("userAnswer").toString();

                    ExamQuestion q = paperQuestions.get(questionId);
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

                    if ("essay".equals(questionType)) {
                        // 问答题先按“待评分”入库，AI 评分并行发起，避免 3 道题串行各等 30 秒。
                        answer.setIsCorrect(null);
                        answer.setScore(0);
                        answerList.add(answer);
                        final ExamQuestion essayQuestion = q;
                        final String essayAnswer = userAnswer;
                        final int essayMaxScore = q.getScore() == null ? 10 : q.getScore();
                        essayFutures.put(answer, java.util.concurrent.CompletableFuture.supplyAsync(() ->
                                examAiGradingService.grade(essayQuestion.getTitle(), essayQuestion.getAnswer(),
                                        essayAnswer, essayMaxScore)));
                        examAiLog.info("AI essay grading dispatched: recordId={}, questionId={}, maxScore={}",
                                recordId, questionId, essayMaxScore);
                    } else {
                        String correct = normalizeAnswer(questionType, q.getAnswer());
                        String submitted = normalizeAnswer(questionType, userAnswer);
                        boolean right = correct != null && correct.equalsIgnoreCase(submitted);
                        answer.setIsCorrect(right ? 1 : 0);
                        answer.setScore(right ? (q.getScore() == null ? 10 : q.getScore()) : 0);
                        answerList.add(answer);
                        totalScore += answer.getScore();
                    }
                }
            }

            // 汇总 AI 评分结果；失败或超时保持 NULL（后台继续显示待评分，可人工补分），与原逻辑一致。
            for (Map.Entry<ExamAnswer, java.util.concurrent.CompletableFuture<ExamAiGradingService.GradeResult>> entry
                    : essayFutures.entrySet()) {
                ExamAnswer answer = entry.getKey();
                try {
                    ExamAiGradingService.GradeResult aiGrade =
                            entry.getValue().get(45, java.util.concurrent.TimeUnit.SECONDS);
                    if (aiGrade != null && aiGrade.isSuccess()) {
                        answer.setScore(aiGrade.getScore());
                        answer.setIsCorrect(aiGrade.getScore() > 0 ? 1 : 0);
                        totalScore += aiGrade.getScore();
                        examAiLog.info("AI essay score will be saved: recordId={}, questionId={}, score={}, confidence={}",
                                recordId, answer.getQuestionId(), aiGrade.getScore(), aiGrade.getConfidence());
                    } else {
                        examAiLog.warn("AI essay score not saved; falling back to manual: recordId={}, questionId={}, reason={}",
                                recordId, answer.getQuestionId(), aiGrade == null ? "null result" : aiGrade.getError());
                    }
                } catch (Exception aiError) {
                    examAiLog.warn("AI essay grading interrupted; falling back to manual: recordId={}, questionId={}, error={}",
                            recordId, answer.getQuestionId(), aiError.getMessage());
                }
            }

            int durationUsed = 0;
            try {
                durationUsed = (int) Math.max(0, Duration.between(
                        LocalDateTime.parse(record.getStartTime(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                        LocalDateTime.now()).getSeconds());
            } catch (Exception ignored) {
            }
            // 事务内完成：清空旧答案 -> 批量写入 -> 记录置为 completed。
            examRepository.saveSubmittedAnswers(recordId, answerList, totalScore, now(), durationUsed, warehouseId);
            ExamRecord scoredRecord = examRepository.recalculateRecordScores(recordId, warehouseId);
            response.put("code", 200);
            response.put("message", "交卷成功");
            response.put("data", scoredRecord == null ? totalScore : scoredRecord.getFinalScore());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            // 出错时释放抢占，避免记录卡在 submitting 状态、考生无法重考。
            if (claimed && recordId != null) {
                try {
                    examRepository.releaseSubmit(recordId, warehouseId);
                } catch (Exception releaseError) {
                    examAiLog.error("release submit claim failed: recordId={}, error={}",
                            recordId, releaseError.getMessage());
                }
            }
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/record/list")
    /**
     * POST /api/exam/record/list：按试卷或考生分页查询考试记录。
     */
    public ResponseEntity<?> listRecords(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer paperId = params.get("paperId") == null ? null : Integer.parseInt(params.get("paperId").toString());
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            String userName = (String) params.get("userName");
            Integer pageNum = params.get("pageNum") == null ? 1 : Integer.parseInt(params.get("pageNum").toString());
            Integer pageSize = params.get("pageSize") == null ? 20 : Integer.parseInt(params.get("pageSize").toString());

            List<ExamRecord> list = examRepository.listRecords(paperId, userName, pageNum, pageSize, warehouseId);
            int count = examRepository.countRecords(paperId, userName, warehouseId);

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

    /**
     * POST /api/exam/record/delete：删除一条成绩记录（需要后台死密码）。
     */
    @PostMapping("/record/delete")
    public ResponseEntity<?> deleteRecord(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String password = params.get("password") == null ? "" : params.get("password").toString();
            if (!"ls123".equals(password)) {
                response.put("code", 403); response.put("message", "删除密码错误");
                return ResponseEntity.ok(response);
            }
            Integer recordId = parseInteger(params.get("recordId") == null ? params.get("id") : params.get("recordId"));
            Integer warehouseId = warehouseId(params);
            if (recordId == null) {
                response.put("code", 400); response.put("message", "成绩记录不能为空");
                return ResponseEntity.ok(response);
            }
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            int rows = examRepository.deleteRecord(recordId, warehouseId);
            response.put("code", rows > 0 ? 200 : 404);
            response.put("message", rows > 0 ? "成绩记录已删除" : "成绩记录不存在");
        } catch (Exception e) {
            e.printStackTrace(); response.put("code", 500); response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/record/my")
    /**
     * POST /api/exam/record/my：查询指定考生的考试记录。
     */
    public ResponseEntity<?> myRecords(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer userId = params.get("userId") == null ? null : Integer.parseInt(params.get("userId").toString());
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            String userName = (String) params.get("userName");
            List<ExamRecord> list = examRepository.getUserRecords(userId, userName, warehouseId);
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
    /**
     * POST /api/exam/record/detail：查询考试记录、答案和实操题详情。
     */
    public ResponseEntity<?> recordDetail(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer recordId = parseInteger(params.get("id"));
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            ExamRecord record = examRepository.getRecordById(recordId, warehouseId);
            if (record == null) { response.put("code",400); response.put("message","考试记录不存在"); return ResponseEntity.ok(response); }
            List<Map<String, Object>> answers = examRepository.listAnswersByRecord(recordId);

            Map<String, Object> data = new HashMap<>();
            data.put("record", record);
            data.put("answers", answers);
            data.put("practicals", examRepository.listPracticalByRecord(recordId, warehouseId));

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
    /**
     * POST /api/exam/record/practical/status：查询考试记录中的实操题状态。
     */
    public ResponseEntity<?> practicalStatus(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        Integer warehouseId = warehouseId(params);
        if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
        response.put("code", 200);
        response.put("data", examRepository.listPracticalByRecord(parseInteger(params.get("recordId")), warehouseId));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/record/gradeEssay")
    /**
     * POST /api/exam/record/gradeEssay：为主观题答案评分并更新总分。
     */
    public ResponseEntity<?> gradeEssay(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer answerId = Integer.parseInt(params.get("answerId").toString());
            Integer recordId = Integer.parseInt(params.get("recordId").toString());
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId) || examRepository.getRecordById(recordId, warehouseId) == null) return warehouseRequired(response, warehouseId);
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
            ExamRecord scoredRecord = examRepository.recalculateRecordScores(recordId, warehouseId);

            response.put("code", 200);
            response.put("message", "评分成功");
            response.put("data", scoredRecord);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    /**
     * POST /api/exam/record/practicalScore：录入线下实操总分（0~100），并刷新最终加权分。
     */
    @PostMapping({"/record/practicalScore", "/record/practical/score"})
    public ResponseEntity<?> updateRecordPracticalScore(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer recordId = parseInteger(params.get("recordId") == null ? params.get("id") : params.get("recordId"));
            Integer practicalScore = parseInteger(params.get("practicalScore") == null ? params.get("score") : params.get("practicalScore"));
            Integer warehouseId = warehouseId(params);
            if (recordId == null || practicalScore == null) {
                response.put("code", 400); response.put("message", "考试记录和实操分不能为空"); return ResponseEntity.ok(response);
            }
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            if (practicalScore < 0 || practicalScore > 100) {
                response.put("code", 400); response.put("message", "实操分必须在0到100之间"); return ResponseEntity.ok(response);
            }
            if (examRepository.getRecordById(recordId, warehouseId) == null) {
                response.put("code", 400); response.put("message", "考试记录不存在"); return ResponseEntity.ok(response);
            }
            int rows = examRepository.updateRecordPracticalScore(recordId, practicalScore, warehouseId);
            if (rows <= 0) { response.put("code", 400); response.put("message", "实操分保存失败"); return ResponseEntity.ok(response); }
            response.put("code", 200);
            response.put("data", examRepository.getRecordById(recordId, warehouseId));
            response.put("message", "实操分已保存，最终分已自动计算");
        } catch (Exception e) {
            e.printStackTrace(); response.put("code", 500); response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping({"/record/certificate/qualify", "/cert/qualify"})
    /**
     * POST /api/exam/record/certificate/qualify：后台向通过考试的记录下发证书资格。
     */
    public ResponseEntity<?> qualifyCertificate(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer recordId = parseInteger(params.get("recordId") == null ? params.get("id") : params.get("recordId"));
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId) || recordId == null) {
                response.put("code", 400);
                response.put("message", recordId == null ? "考试记录不能为空" : "请选择有效仓库");
                return ResponseEntity.ok(response);
            }
            ExamRecord record = examRepository.getRecordById(recordId, warehouseId);
            if (record == null) {
                response.put("code", 400);
                response.put("message", "考试记录不存在");
                return ResponseEntity.ok(response);
            }
            if (!"completed".equals(record.getStatus())) {
                response.put("code", 400);
                response.put("message", "考试尚未完成，不能下发证书资格");
                return ResponseEntity.ok(response);
            }
            int score = record.getFinalScore() == null
                    ? (record.getScore() == null ? 0 : record.getScore()) : record.getFinalScore();
            if (score < 70) {
                response.put("code", 400);
                response.put("message", "最终得分必须达到70分，不能下发证书资格");
                return ResponseEntity.ok(response);
            }
            if (!Integer.valueOf(1).equals(record.getEssayGraded())) {
                response.put("code", 400);
                response.put("message", "问答题尚未完成评分，不能下发证书资格");
                return ResponseEntity.ok(response);
            }
            if (!Integer.valueOf(1).equals(record.getCertificateEligible())) {
                int rows = examRepository.qualifyCertificate(recordId, warehouseId);
                if (rows <= 0) {
                    response.put("code", 400);
                    response.put("message", "证书资格下发失败，请刷新后重试");
                    return ResponseEntity.ok(response);
                }
                record = examRepository.getRecordById(recordId, warehouseId);
            }
            response.put("code", 200);
            response.put("data", record);
            response.put("message", "证书资格已下发");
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
        // 题库判断题使用 0/1 保存答案，考生端仍提交“错/对”。统一归一化后再比较，
        // 同时兼容历史题目中可能保存的“错/对”“√/×”答案。
        if ("judge".equals(type)) {
            if ("1".equals(value) || "对".equals(value) || "√".equals(value)
                    || "正确".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value)) {
                return "1";
            }
            if ("0".equals(value) || "错".equals(value) || "×".equals(value)
                    || "错误".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
                return "0";
            }
        }
        return value;
    }

    @PostMapping("/examiner/login")
    /**
     * POST /api/exam/examiner/login：登录考官账号。
     */
    public ResponseEntity<?> examinerLogin(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            ExamUser user = examRepository.examinerLogin(params.get("name")==null?null:params.get("name").toString(), params.get("password")==null?null:params.get("password").toString(), warehouseId);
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
    /**
     * POST /api/exam/examiner/account/list：查询考官账号列表。
     */
    public ResponseEntity<?> listExaminerAccounts(@RequestBody(required=false) Map<String,Object> params) {
        Map<String, Object> response = new HashMap<>();
        Integer warehouseId = warehouseId(params);
        if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
        response.put("code", 200);
        response.put("data", examRepository.listExaminers(warehouseId));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/account/add")
    /**
     * POST /api/exam/examiner/account/add：新增考官账号。
     */
    public ResponseEntity<?> addExaminerAccount(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            ExamUser user = new ExamUser();
            user.setName(params.get("name") == null ? null : params.get("name").toString());
            user.setCode(params.get("code") == null ? null : params.get("code").toString());
            user.setPassword(params.get("password") == null ? null : params.get("password").toString());
            user.setType("examiner");
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            user.setWarehouseId(warehouseId);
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
    /**
     * POST /api/exam/examiner/account/update：修改考官账号信息及分数。
     */
    public ResponseEntity<?> updateExaminerAccount(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer id = Integer.parseInt(params.get("id").toString());
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            Integer examinerScore = parseInteger(params.get("examinerScore") == null
                    ? params.get("score") : params.get("examinerScore"));
            if (examinerScore != null && (examinerScore < 0 || examinerScore > 10)) {
                response.put("code", 400);
                response.put("message", "考官分数必须在0到10之间");
                return ResponseEntity.ok(response);
            }
            int rows = examRepository.updateExaminer(id, (String) params.get("name"),
                    (String) params.get("code"), (String) params.get("password"), examinerScore, warehouseId);
            response.put("code", rows > 0 ? 200 : 400);
            response.put("message", rows > 0 ? "考官账号已更新" : "考官账号不存在");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/account/delete")
    /**
     * POST /api/exam/examiner/account/delete：删除考官账号。
     */
    public ResponseEntity<?> deleteExaminerAccount(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        Integer warehouseId = warehouseId(params);
        if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
        int rows = examRepository.deleteExaminer(parseInteger(params.get("id")), warehouseId);
        response.put("code", rows > 0 ? 200 : 400);
        response.put("message", rows > 0 ? "考官账号已删除" : "考官账号不存在");
        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/exam/account/deductScore 或 /api/exam/examiner/account/deductScore：管理员扣减考官分数。
     */
    @PostMapping({"/account/deductScore", "/examiner/account/deductScore"})
    public ResponseEntity<?> deductExaminerScore(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer id = parseInteger(params.get("id"));
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            Integer deductScore = parseInteger(params.get("deductScore") == null
                    ? (params.get("scoreDeduct") == null ? params.get("score") : params.get("scoreDeduct"))
                    : params.get("deductScore"));
            if (id == null || deductScore == null || deductScore < 1 || deductScore > 10) {
                response.put("code", 400);
                response.put("message", "扣分值必须为1到10的整数");
                return ResponseEntity.ok(response);
            }
            ExamUser examiner = examRepository.getUserById(id, warehouseId);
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
            int rows = examRepository.deductExaminerScore(id, deductScore, warehouseId);
            if (rows <= 0) {
                response.put("code", 400);
                response.put("message", "考官账号不存在");
                return ResponseEntity.ok(response);
            }
            response.put("code", 200);
            response.put("data", examRepository.getUserById(id, warehouseId));
            response.put("message", "考官分数已扣减");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/papers")
    /**
     * POST /api/exam/examiner/papers：查询已发布的试卷列表。
     */
    public ResponseEntity<?> examinerPapers(@RequestBody(required=false) Map<String,Object> params) {
        Map<String, Object> response = new HashMap<>();
        Integer warehouseId = warehouseId(params);
        if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
        response.put("code", 200);
        response.put("data", examRepository.listPublishedPapers(warehouseId));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/records")
    /**
     * POST /api/exam/examiner/records：查询指定试卷的考生考试记录。
     */
    public ResponseEntity<?> examinerRecords(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        Integer paperId = Integer.parseInt(params.get("paperId").toString());
        Integer warehouseId = warehouseId(params);
        if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
        response.put("code", 200);
        response.put("data", examRepository.listExaminerRecords(paperId, warehouseId));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/practical/detail")
    /**
     * POST /api/exam/examiner/practical/detail：查询考生实操题详情。
     */
    public ResponseEntity<?> examinerPracticalDetail(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer recordId = Integer.parseInt(params.get("recordId").toString());
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId) || examRepository.getRecordById(recordId, warehouseId) == null) return warehouseRequired(response, warehouseId);
            response.put("code", 200);
            response.put("data", examRepository.listPracticalByRecord(recordId, warehouseId));
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "加载实操题失败：" + e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/practical/complete")
    /**
     * POST /api/exam/examiner/practical/complete：考官完成实操题评分及记录。
     */
    public ResponseEntity<?> completePractical(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer practicalId = Integer.parseInt(params.get("practicalId").toString());
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            Integer examinerId = params.get("examinerId") == null ? null : Integer.parseInt(params.get("examinerId").toString());
            if (examinerId != null) {
                ExamUser examiner = examRepository.getUserById(examinerId, warehouseId);
                if (examiner == null || !"examiner".equals(examiner.getType())) {
                    response.put("code",400); response.put("message","考官账号不存在或不属于当前仓库"); return ResponseEntity.ok(response);
                }
            }
            Integer score = Integer.parseInt(params.get("score").toString());
            ExamPractical practical = examRepository.getPracticalById(practicalId, warehouseId);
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
                    (String) params.get("photos"), (String) params.get("remark"), warehouseId);
            if (examinerId != null) {
                examRepository.assignExaminerToRecord(practicalId, examinerId, warehouseId);
            }
            ExamRecord scoredRecord = examRepository.getRecordById(practical.getRecordId(), warehouseId);
            if (scoredRecord != null) {
                examRepository.updateRecordPracticalScore(practical.getRecordId(),
                        examRepository.sumPracticalScore(practical.getRecordId()), warehouseId);
            }
            response.put("code", 200);
            response.put("data", examRepository.getRecordById(practical.getRecordId(), warehouseId));
            response.put("message", "实操题已完成，最终分已自动计算");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/examiner/practical/score")
    /**
     * POST /api/exam/examiner/practical/score：修改实操题得分并刷新考试总分。
     */
    public ResponseEntity<?> updatePracticalScore(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer practicalId = Integer.parseInt(params.get("practicalId").toString());
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            Integer score = Integer.parseInt(params.get("score").toString());
            ExamPractical practical = examRepository.getPracticalById(practicalId, warehouseId);
            if (practical == null || score < 0 || score > (practical.getQuestionScore() == null ? 100 : practical.getQuestionScore())) {
                response.put("code", 400);
                response.put("message", "分数无效");
                return ResponseEntity.ok(response);
            }
            examRepository.updatePracticalScore(practicalId, score, warehouseId);
            if (practical.getRecordId() != null) {
                examRepository.updateRecordPracticalScore(practical.getRecordId(),
                        examRepository.sumPracticalScore(practical.getRecordId()), warehouseId);
            }
            response.put("code", 200);
            response.put("data", practical.getRecordId() == null ? null : examRepository.getRecordById(practical.getRecordId(), warehouseId));
            response.put("message", "分数已更新，最终分已自动计算");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    // ==================== 账号管理（原考官账号 -> 账号管理） ====================

    @PostMapping("/account/list")
    /**
     * POST /api/exam/account/list：按关键字分页查询系统账号。
     */
    public ResponseEntity<?> listAccounts(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String keyword = (String) params.get("keyword");
            String department = params.get("department") == null ? null : params.get("department").toString().trim();
            Integer pageNum = params.get("pageNum") == null ? 1 : Integer.parseInt(params.get("pageNum").toString());
            Integer pageSize = params.get("pageSize") == null ? 20 : Integer.parseInt(params.get("pageSize").toString());
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            List<ExamUser> list = examRepository.listAccounts(keyword, pageNum, pageSize, warehouseId, department);
            int count = examRepository.countAccounts(keyword, warehouseId, department);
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
    /**
     * POST /api/exam/account/add：新增系统账号。
     */
    public ResponseEntity<?> addAccount(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String name = params.get("name") == null ? null : params.get("name").toString();
            if (name == null || name.trim().isEmpty()) {
                response.put("code", 400);
                response.put("message", "姓名不能为空");
                return ResponseEntity.ok(response);
            }
            ExamUser user = new ExamUser();
            user.setName(name.trim());
            user.setCode(params.get("code") == null ? null : params.get("code").toString());
            String accountType = params.get("type") == null ? "student" : params.get("type").toString().trim();
            user.setType(accountType.isEmpty() ? "student" : accountType);
            user.setPassword(params.get("password") == null ? null : params.get("password").toString());
            user.setIdentity(params.get("identity") == null ? null : params.get("identity").toString());
            user.setDepartment(params.get("department") == null ? null : params.get("department").toString().trim());
            Integer warehouseId = warehouseId(params);
            if (!"admin".equals(user.getType()) && !validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            user.setWarehouseId("admin".equals(user.getType()) ? null : warehouseId);
            Integer examinerScore = parseInteger(params.get("examinerScore") == null
                    ? params.get("score") : params.get("examinerScore"));
            if ("examiner".equals(user.getType()) && examinerScore != null &&
                    (examinerScore < 0 || examinerScore > 10)) {
                response.put("code", 400);
                response.put("message", "考官分数必须在0到10之间");
                return ResponseEntity.ok(response);
            }
            if ("examiner".equals(user.getType())) user.setExaminerScore(examinerScore);
            user.setCreateTime(now());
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
    /**
     * POST /api/exam/account/update：修改系统账号信息。
     */
    public ResponseEntity<?> updateAccount(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer id = Integer.parseInt(params.get("id").toString());
            Integer warehouseId = warehouseId(params);
            String type = (String) params.get("type");
            if (!"admin".equals(type) && !validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            Integer examinerScore = parseInteger(params.get("examinerScore") == null
                    ? params.get("score") : params.get("examinerScore"));
            if ("examiner".equals(type) && examinerScore != null &&
                    (examinerScore < 0 || examinerScore > 10)) {
                response.put("code", 400);
                response.put("message", "考官分数必须在0到10之间");
                return ResponseEntity.ok(response);
            }
            int rows = examRepository.updateAccountWithDepartment(id, (String) params.get("name"),
                    (String) params.get("code"), (String) params.get("password"),
                    type, (String) params.get("identity"),
                    params.get("department") == null ? null : params.get("department").toString(),
                    examinerScore, warehouseId);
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
    /**
     * POST /api/exam/account/delete：删除系统账号。
     */
    public ResponseEntity<?> deleteAccount(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        Integer warehouseId = warehouseId(params);
        if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
        int rows = examRepository.deleteAccount(parseInteger(params.get("id")), warehouseId);
        response.put("code", rows > 0 ? 200 : 400);
        response.put("message", rows > 0 ? "账号已删除" : "账号不存在");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/account/batchAdd")
    /**
     * POST /api/exam/account/batchAdd：批量导入系统账号。
     */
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
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            String batchDepartment = params.get("department") == null ? null : params.get("department").toString().trim();
            int count = 0;
            for (String name : names) {
                if (name == null || name.trim().isEmpty()) continue;
                // 跳过已存在的同名账号
                if (examRepository.getUserByName(name.trim(), warehouseId) != null) continue;
                ExamUser user = new ExamUser();
                user.setName(name.trim());
                user.setCode("");
                user.setType("student");
                user.setPassword("");
                user.setIdentity("");
                user.setDepartment(batchDepartment);
                user.setWarehouseId(warehouseId);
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
    /**
     * POST /api/exam/cert/generate：为考生考试生成证书编码。
     */
    public ResponseEntity<?> generateCert(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer userId = params.get("userId") == null ? null : Integer.parseInt(params.get("userId").toString());
            String userName = (String) params.get("userName");
            Integer paperId = Integer.parseInt(params.get("paperId").toString());
            Integer recordId = parseInteger(params.get("recordId"));
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            if (userName == null || userName.trim().isEmpty()) {
                response.put("code", 400);
                response.put("message", "考生信息不能为空");
                return ResponseEntity.ok(response);
            }
            userName = userName.trim();

            // 一人一场考试只对应一个证书编码：已存在则直接返回，不重复生成
            ExamCertificate exist = examRepository.getCertByUserPaper(userId, userName, paperId, warehouseId);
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

            ExamRecord record;
            if (recordId != null) {
                record = examRepository.getRecordById(recordId, warehouseId);
            } else {
                Integer latestId = examRepository.getRecordIdByUserAndPaper(
                        paperId, userId, userName, null, warehouseId);
                record = latestId == null ? null : examRepository.getRecordById(latestId, warehouseId);
            }
            if (record == null || !"completed".equals(record.getStatus())) {
                response.put("code", 400);
                response.put("message", "考试尚未完成，暂不能初始化证书");
                return ResponseEntity.ok(response);
            }
            if (!Objects.equals(record.getPaperId(), paperId)) {
                response.put("code", 400);
                response.put("message", "考试记录与试卷不匹配");
                return ResponseEntity.ok(response);
            }
            int recordScore = record.getFinalScore() == null
                    ? (record.getScore() == null ? 0 : record.getScore()) : record.getFinalScore();
            if (recordScore < 70) {
                response.put("code", 400);
                response.put("message", "最终得分必须达到70分，不能初始化证书");
                return ResponseEntity.ok(response);
            }
            if (!Integer.valueOf(1).equals(record.getEssayGraded())) {
                response.put("code", 400);
                response.put("message", "问答题尚未完成评分，不能初始化证书");
                return ResponseEntity.ok(response);
            }
            if (!Integer.valueOf(1).equals(record.getCertificateEligible())) {
                response.put("code", 400);
                response.put("message", "证书资格尚未由后台下发");
                return ResponseEntity.ok(response);
            }

            ExamPaper paper = examRepository.getPaperById(paperId, warehouseId);
            String paperTitle = paper == null ? "" : paper.getTitle();
            String certCode = genCertCode();
            ExamCertificate cert = new ExamCertificate();
            cert.setCertCode(certCode);
            cert.setUserId(userId);
            cert.setUserName(userName);
            cert.setPaperId(paperId);
            cert.setWarehouseId(warehouseId);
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

    /**
     * POST /api/exam/examiner/cert/search 或 /api/exam/cert/search：按员工姓名查询证书。
     */
    @PostMapping({"/examiner/cert/search", "/cert/search"})
    public ResponseEntity<?> searchCertificatesForExaminer(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String userName = params.get("userName") == null ? "" : params.get("userName").toString().trim();
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            if (userName.isEmpty()) {
                response.put("code", 400);
                response.put("message", "员工姓名不能为空");
                return ResponseEntity.ok(response);
            }
            response.put("code", 200);
            response.put("data", examRepository.listCertsByUserName(userName, warehouseId));
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/exam/examiner/cert/deduct 或 /api/exam/cert/deduct：扣减证书分数，最低为 0。
     */
    @PostMapping({"/examiner/cert/deduct", "/cert/deduct"})
    public ResponseEntity<?> deductCertificateScore(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer id = parseInteger(params.get("id"));
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            Integer deductScore = parseInteger(params.get("deductScore") == null
                    ? params.get("score") : params.get("deductScore"));
            if (id == null || deductScore == null || deductScore < 1 || deductScore > 10) {
                response.put("code", 400);
                response.put("message", "扣分值必须为1到10的整数");
                return ResponseEntity.ok(response);
            }
            ExamCertificate cert = examRepository.getCertById(id, warehouseId);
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
            int rows = examRepository.deductCertificateScore(id, deductScore, warehouseId);
            if (rows <= 0) {
                response.put("code", 400);
                response.put("message", "证书分数扣减失败");
                return ResponseEntity.ok(response);
            }
            response.put("code", 200);
            response.put("data", examRepository.getCertById(id, warehouseId));
            response.put("message", "证书分数已扣减");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/cert/get")
    /**
     * POST /api/exam/cert/get：查询考生在指定试卷上的证书。
     */
    public ResponseEntity<?> getCert(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer userId = params.get("userId") == null ? null : Integer.parseInt(params.get("userId").toString());
            String userName = (String) params.get("userName");
            Integer paperId = Integer.parseInt(params.get("paperId").toString());
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            ExamCertificate cert = examRepository.getCertByUserPaper(userId, userName, paperId, warehouseId);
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
    /**
     * POST /api/exam/cert/list：按条件分页查询证书编码。
     */
    public ResponseEntity<?> listCerts(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String keyword = (String) params.get("keyword");
            Integer status = params.get("status") == null ? null : Integer.parseInt(params.get("status").toString());
            Integer usedToday = params.get("usedToday") == null ? null : Integer.parseInt(params.get("usedToday").toString());
            Integer pageNum = params.get("pageNum") == null ? 1 : Integer.parseInt(params.get("pageNum").toString());
            Integer pageSize = params.get("pageSize") == null ? 20 : Integer.parseInt(params.get("pageSize").toString());
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            List<ExamCertificate> list = examRepository.listCerts(keyword, status, usedToday, pageNum, pageSize, warehouseId);
            int count = examRepository.countCerts(keyword, status, usedToday, warehouseId);
            int usedCount = examRepository.countCertsUsedToday(warehouseId);
            int totalCount = examRepository.countCertsTotal(warehouseId);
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
    /**
     * POST /api/exam/cert/revoke：注销证书编码。
     */
    public ResponseEntity<?> revokeCert(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        Integer warehouseId = warehouseId(params);
        if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
        int rows = examRepository.updateCertStatus(parseInteger(params.get("id")), 0, warehouseId);
        response.put("code", rows > 0 ? 200 : 400);
        response.put("message", rows > 0 ? "证书已注销" : "证书不存在");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/cert/enable")
    /**
     * POST /api/exam/cert/enable：启用已注销或停用的证书编码。
     */
    public ResponseEntity<?> enableCert(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        Integer warehouseId = warehouseId(params);
        if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
        int rows = examRepository.updateCertStatus(parseInteger(params.get("id")), 1, warehouseId);
        response.put("code", rows > 0 ? 200 : 400);
        response.put("message", rows > 0 ? "证书已启用" : "证书不存在");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/cert/markUsed")
    /**
     * POST /api/exam/cert/markUsed：标记证书当日已使用。
     */
    public ResponseEntity<?> markCertUsed(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            int rows;
            if (params.get("id") != null) {
                rows = examRepository.markCertUsed(Integer.parseInt(params.get("id").toString()), warehouseId);
            } else {
                ExamCertificate cert = examRepository.getCertByCode(params.get("certCode") == null ? null : params.get("certCode").toString(), warehouseId);
                rows = cert == null ? 0 : examRepository.markCertUsed(cert.getId(), warehouseId);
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
    /**
     * POST /api/exam/cert/suspend：停用证书编码。
     */
    public ResponseEntity<?> suspendCert(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        Integer warehouseId = warehouseId(params);
        if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
        int rows = examRepository.updateCertStatus(parseInteger(params.get("id")), 2, warehouseId);
        response.put("code", rows > 0 ? 200 : 400);
        response.put("message", rows > 0 ? "证书已停用" : "证书不存在");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/cert/unlock")
    /**
     * POST /api/exam/cert/unlock：校验证书编码并执行当日解锁。
     */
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
            Integer warehouseId = warehouseId(params);
            if (!validWarehouseId(warehouseId)) return warehouseRequired(response, warehouseId);
            ExamCertificate cert = examRepository.getCertByCode(certCode, warehouseId);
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
            int rows = examRepository.markCertUsed(cert.getId(), warehouseId);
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
