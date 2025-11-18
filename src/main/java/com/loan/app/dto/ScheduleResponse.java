package com.loan.app.dto;

import java.util.List;

public class ScheduleResponse {
    private String loanId;
    private List<InstallmentDTO> schedule;

    // Constructors
    public ScheduleResponse() {
    }

    public ScheduleResponse(String loanId, List<InstallmentDTO> schedule) {
        this.loanId = loanId;
        this.schedule = schedule;
    }

    // Getters and Setters
    public String getLoanId() {
        return loanId;
    }

    public void setLoanId(String loanId) {
        this.loanId = loanId;
    }

    public List<InstallmentDTO> getSchedule() {
        return schedule;
    }

    public void setSchedule(List<InstallmentDTO> schedule) {
        this.schedule = schedule;
    }
}

