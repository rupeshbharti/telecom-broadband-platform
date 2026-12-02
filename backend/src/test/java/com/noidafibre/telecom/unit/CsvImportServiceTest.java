package com.noidafibre.telecom.unit;

import com.noidafibre.telecom.dto.ImportDto;
import com.noidafibre.telecom.entity.*;
import com.noidafibre.telecom.importer.CircleInferenceNormalizer;
import com.noidafibre.telecom.importer.TowerNormalizer;
import com.noidafibre.telecom.repository.*;
import com.noidafibre.telecom.service.AuditService;
import com.noidafibre.telecom.service.ComplaintDedupeService;
import com.noidafibre.telecom.service.CsvImportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CsvImportServiceTest {

    @Mock private SubscriberRepository subscriberRepository;
    @Mock private PlanRepository planRepository;
    @Mock private RechargeRepository rechargeRepository;
    @Mock private UsageRecordRepository usageRecordRepository;
    @Mock private ComplaintRepository complaintRepository;
    @Mock private ImportRejectionRepository rejectionRepository;
    @Mock private CircleInferenceNormalizer circleNormalizer;
    @Mock private TowerNormalizer towerNormalizer;
    @Mock private ComplaintDedupeService dedupeService;
    @Mock private AuditService auditService;

    private CsvImportService importService;

    @BeforeEach
    void setUp() {
        importService = new CsvImportService(
                subscriberRepository, planRepository, rechargeRepository,
                usageRecordRepository, complaintRepository, rejectionRepository,
                circleNormalizer, towerNormalizer, dedupeService, auditService);
    }

    @Test
    void processesValidMessyAndRejectedRowsAccurately() {
        String csv = """
                recordType,accountNumber,planCode,circleCode,amount,paymentRef,towerCode,date,dataUsedMb,category,description,source
                RECHARGE,SUB-NOIDA-10001,FIBRE-200M-30D,,799.00,PAY-1,,,,,,
                RECHARGE,SUB-NOIDA-10001,FIBRE-200M-30D,,799.00,PAY-DUP,,,,,,
                RECHARGE,SUB-NOIDA-10001,FIBRE-200M-30D,DEL,-10.00,PAY-NEG,,,,,,
                USAGE,SUB-NOIDA-10001,,,,,UNREG-99,2026-11-21,5000.00,,,
                COMPLAINT,SUB-NOIDA-10001,,,,,NOIDA-SEC62-01,,,LOS_RED_LIGHT,Blinking LOS light on router,APP
                """;

        TelecomCircle upe = TelecomCircle.builder().id(2L).code("UPE").build();
        Subscriber sub = Subscriber.builder().id(1L).accountNumber("SUB-NOIDA-10001").circle(upe).build();
        Plan plan = Plan.builder().id(2L).code("FIBRE-200M-30D").build();
        Tower tower = Tower.builder().id(1L).towerCode("NOIDA-SEC62-01").build();

        when(subscriberRepository.findByAccountNumberAndDeletedAtIsNull("SUB-NOIDA-10001"))
                .thenReturn(Optional.of(sub));
        when(planRepository.findByCodeIgnoreCase("FIBRE-200M-30D")).thenReturn(Optional.of(plan));
        when(rechargeRepository.findByPaymentRef("PAY-1")).thenReturn(Optional.empty());
        when(rechargeRepository.findByPaymentRef("PAY-DUP")).thenReturn(Optional.of(new Recharge()));
        when(rechargeRepository.findByPaymentRef("PAY-NEG")).thenReturn(Optional.empty());
        when(circleNormalizer.resolve("", sub, null))
                .thenReturn(new CircleInferenceNormalizer.CircleResolution(upe, true));
        when(towerNormalizer.resolve("UNREG-99"))
                .thenReturn(new TowerNormalizer.TowerResolution(null, "UNREG-99", "UNMATCHED"));
        when(towerNormalizer.resolve("NOIDA-SEC62-01"))
                .thenReturn(new TowerNormalizer.TowerResolution(tower, "NOIDA-SEC62-01", "MATCHED"));
        when(dedupeService.computeDedupeKey(any(), any(), any(), any())).thenReturn("hash1");
        when(dedupeService.findOpenDuplicate(any(), any())).thenReturn(Optional.empty());

        MockMultipartFile file = new MockMultipartFile(
                "file", "messy.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        ImportDto.Summary summary = importService.importCsv(file, "admin");

        assertThat(summary.totalRows()).isEqualTo(5);
        assertThat(summary.acceptedCount()).isEqualTo(3);
        assertThat(summary.duplicateSkippedCount()).isEqualTo(1);
        assertThat(summary.rejectedCount()).isEqualTo(1);
        assertThat(summary.inferredCircleCount()).isEqualTo(1);
        assertThat(summary.unmatchedTowerCount()).isEqualTo(1);
        verify(rejectionRepository, times(1)).save(any(ImportRejection.class));
    }
}
