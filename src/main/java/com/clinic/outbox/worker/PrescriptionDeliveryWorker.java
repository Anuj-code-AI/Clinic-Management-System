package com.clinic.outbox.worker;

import com.clinic.common.time.TimeProvider;
import com.clinic.outbox.dto.request.PrescriptionDeliveryJob;
import com.clinic.outbox.service.PrescriptionDeliveryClaimService;
import com.clinic.outbox.service.PrescriptionDeliveryProcessor;
import com.clinic.outbox.service.PrescriptionDeliveryResultService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class PrescriptionDeliveryWorker {

    private final PrescriptionDeliveryClaimService claimService;
    private final PrescriptionDeliveryProcessor deliveryProcessor;
    private final PrescriptionDeliveryResultService resultService;
    private final TimeProvider timeProvider;

    @Value("${app.prescription.delivery.batch-size:10}")
    private int batchSize;

    @Scheduled(
            fixedDelayString =
                    "${app.prescription.delivery.fixed-delay-ms:10000}"
    )
    public void processPendingDeliveries() {

        List<PrescriptionDeliveryJob> jobs =
                claimService.claimBatch(batchSize);

        for (PrescriptionDeliveryJob job : jobs) {
            process(job);
        }
    }

    private void process(PrescriptionDeliveryJob job) {

        try {
            String messageSid = deliveryProcessor.sendPrescription(
                    job.prescriptionId(),
                    job.patientId(),
                    job.recipientPhone()
            );

            resultService.markSubmitted(job.id(), messageSid);

        } catch (Exception exception) {

            int nextAttempt = job.attemptCount() + 1;

            long delaySeconds = Math.min(
                    3600,
                    30L * (1L << Math.min(nextAttempt - 1, 7))
            );

            OffsetDateTime retryAt =
                    timeProvider.nowUtcOffsetDateTime().plusSeconds(delaySeconds);

            // Do not persist raw exception messages: they may contain
            // phone numbers, URLs or other sensitive information.
            resultService.markFailed(
                    job.id(),
                    exception.getClass().getSimpleName(),
                    retryAt
            );

            log.warn(
                    "Prescription delivery failed. Outbox ID: {}, attempt: {}",
                    job.id(),
                    nextAttempt
            );
        }
    }
}
