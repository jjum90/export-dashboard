package com.export.dashboard.batch.service;

import java.util.List;

/**
 * 배치 작업 알림 서비스 인터페이스
 * 성공/실패/경고 알림을 여러 채널(로그, 이메일, Slack 등)로 발송할 수 있도록 확장 가능
 */
public interface BatchNotificationService {

    /**
     * 배치 작업 성공 알림
     *
     * @param jobName         Job 이름
     * @param processedCount  처리된 항목 수
     * @param durationSeconds 소요 시간(초)
     */
    void notifyJobSuccess(String jobName, long processedCount, long durationSeconds);

    /**
     * 배치 작업 실패 알림
     *
     * @param jobName    Job 이름
     * @param exceptions 발생한 예외 목록
     */
    void notifyJobFailure(String jobName, List<Throwable> exceptions);

    /**
     * 데이터 검증 경고 알림
     *
     * @param jobName Job 이름
     * @param message 경고 메시지
     */
    void notifyValidationWarning(String jobName, String message);
}
