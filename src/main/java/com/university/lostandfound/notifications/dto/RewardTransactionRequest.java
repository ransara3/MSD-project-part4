package com.university.lostandfound.notifications.dto;

import com.university.lostandfound.notifications.entity.RewardTransactionType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RewardTransactionRequest {

    @NotNull
    private Long userId;

    @Min(1)
    private int points;

    @NotNull
    private RewardTransactionType transactionType;

    @NotBlank
    private String description;

    private Long referenceId;
}
