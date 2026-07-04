package org.example.service;

import org.example.model.Interview;
import org.example.model.Orders;
import org.example.repository.InterviewRepository;
import org.example.repository.YearRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Service
public class InterviewService {
    @Autowired
    private InterviewRepository interviewRepository;

    public boolean commitInterview(Interview interview){
        LocalDate now = LocalDate.now();

        int ages = Period.between(interview.getBirthDay(), now).getYears();
        int result = interviewRepository.commitInterview(interview,ages);
        return result > 0;
    }
    public boolean userLogin(Interview interview){
        int result = interviewRepository.userLogin(interview);
        return result > 0;
    }
    public List<Interview> getCommitListAll(){
        return interviewRepository.getCommitListAll();
    }
    public List<Interview> getCommitList(Interview interview){
        return interviewRepository.getCommitList(interview);
    }
    public List<Interview> getCompleteListAll(){
        return interviewRepository.getCompleteListAll();
    }
    public List<Interview> getCompleteList(Interview interview){
        return interviewRepository.getCompleteList(interview);
    }
    public boolean commitRemark(Interview interview){
        int result = interviewRepository.commitRemark(interview);
        return result>0;
    }
    public boolean commitProbation(Interview interview){
        int result = interviewRepository.commitProbation(interview);
        return result>0;
    }
    public List<Interview> getDetailData(Interview interview){
        return interviewRepository.getDetailData(interview);
    }
    public List<Interview> getCompleteDetailData(Interview interview){
        return interviewRepository.getCompleteDetailData(interview);
    }
    public boolean pushInterview(Interview interview){
        int result = interviewRepository.pushInterview(interview);
        return result > 0;
    }
    public boolean startProbation(Interview interview){
        int result = interviewRepository.startProbation(interview);
        return result > 0;
    }
    public boolean endProbation(Interview interview){
        int result = interviewRepository.endProbation(interview);
        return result > 0;
    }
    public boolean outInterview(Interview interview){
        int result = interviewRepository.outInterview(interview);
        return result > 0;
    }
    public Map<String, Object> checkAllRecord(Interview interview){
        Long pageSize = interview.getPageSize() == null ? 500 : interview.getPageSize();
        Long pageNum = interview.getPageNum() == null ? 1 : interview.getPageNum();

        Long offset = (pageNum - 1) * pageSize;

        return interviewRepository.checkAllRecord(interview, pageSize, offset);
    }

}
