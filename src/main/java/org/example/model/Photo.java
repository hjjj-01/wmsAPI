package org.example.model;


public class Photo {
    private Long id;
    private String fileName;  // 文件名
    private String filePath;  // Linux 文件路径
    private Integer logs_id; //订单编号
    private String person; //订单存储时的状态

    public String getFilePath() {
        return filePath;
    }
    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }
    public String getFileName() {
        return fileName;
        }
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }
    public Integer getLogsId(){
        return logs_id;
    }
    public void setLogsId(Integer logs_id){
        this.logs_id = logs_id;
    }
    public String getPerson(){
        return person;
    }
    public void setPerson(String person) {
        this.person = person;
    }

}
