package com.teamfifai.libraryadmin.data.dto;

/** Phản hồi POST /dat-truoc/{id}/nhan: phiếu mượn vừa tạo và lượt đặt đã DA_NHAN. */
public class IssueResultDto {
    public LoanDto phieuMuon;
    public ReservationDto datTruoc;
}
