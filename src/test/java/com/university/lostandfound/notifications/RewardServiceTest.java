package com.university.lostandfound.notifications;

import com.university.lostandfound.notifications.dto.RewardBalanceResponse;
import com.university.lostandfound.notifications.dto.RewardLedgerEntryResponse;
import com.university.lostandfound.notifications.dto.RewardTransactionRequest;
import com.university.lostandfound.notifications.entity.RewardLedgerEntry;
import com.university.lostandfound.notifications.entity.RewardTransactionType;
import com.university.lostandfound.notifications.repository.RewardLedgerRepository;
import com.university.lostandfound.notifications.service.RewardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RewardServiceTest {

    @Mock
    private RewardLedgerRepository rewardLedgerRepository;

    @InjectMocks
    private RewardService rewardService;

    private RewardLedgerEntry savedEntry;

    @BeforeEach
    void setUp() {
        savedEntry = RewardLedgerEntry.builder()
                .id(1L)
                .userId(10L)
                .points(50)
                .transactionType(RewardTransactionType.CREDIT)
                .description("Submitted found item")
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void recordCredit_savesAndReturnsEntry() {
        when(rewardLedgerRepository.save(any(RewardLedgerEntry.class))).thenReturn(savedEntry);

        RewardTransactionRequest req = new RewardTransactionRequest();
        req.setUserId(10L);
        req.setPoints(50);
        req.setTransactionType(RewardTransactionType.CREDIT);
        req.setDescription("Submitted found item");

        RewardLedgerEntryResponse response = rewardService.recordTransaction(req);

        assertThat(response.getPoints()).isEqualTo(50);
        assertThat(response.getTransactionType()).isEqualTo(RewardTransactionType.CREDIT);
    }

    @Test
    void recordDebit_insufficientBalance_throwsException() {
        when(rewardLedgerRepository.calculateBalanceByUserId(10L)).thenReturn(10);

        RewardTransactionRequest req = new RewardTransactionRequest();
        req.setUserId(10L);
        req.setPoints(100);
        req.setTransactionType(RewardTransactionType.DEBIT);
        req.setDescription("Redeem reward");

        assertThatThrownBy(() -> rewardService.recordTransaction(req))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient reward points");
    }

    @Test
    void getBalanceAndHistory_returnsCorrectBalance() {
        when(rewardLedgerRepository.calculateBalanceByUserId(10L)).thenReturn(150);
        when(rewardLedgerRepository.findByUserIdOrderByCreatedAtDesc(10L))
                .thenReturn(List.of(savedEntry));

        RewardBalanceResponse response = rewardService.getBalanceAndHistory(10L);

        assertThat(response.getBalance()).isEqualTo(150);
        assertThat(response.getHistory()).hasSize(1);
    }

    @Test
    void getBalance_returnsValue() {
        when(rewardLedgerRepository.calculateBalanceByUserId(10L)).thenReturn(75);
        assertThat(rewardService.getBalance(10L)).isEqualTo(75);
    }
}
