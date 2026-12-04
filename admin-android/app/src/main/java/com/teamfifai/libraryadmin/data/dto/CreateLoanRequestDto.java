package com.teamfifai.libraryadmin.data.dto;

public class CreateLoanRequestDto {
    public String banDocId;
    public String banSachId;

    public CreateLoanRequestDto(String banDocId, String banSachId) {
        this.banDocId = banDocId;
        this.banSachId = banSachId;
    }
}
