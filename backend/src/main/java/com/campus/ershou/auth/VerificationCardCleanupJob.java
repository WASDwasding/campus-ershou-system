package com.campus.ershou.auth;

import com.campus.ershou.common.file.FileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 校园卡证件照在审核结束满 30 天后删除物理文件，保留审核记录。
 */
@Component
public class VerificationCardCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(VerificationCardCleanupJob.class);

    private final CampusVerificationMapper verificationMapper;
    private final FileService fileService;

    public VerificationCardCleanupJob(CampusVerificationMapper verificationMapper, FileService fileService) {
        this.verificationMapper = verificationMapper;
        this.fileService = fileService;
    }

    @Scheduled(cron = "0 30 3 * * *", zone = "Asia/Shanghai")
    public void cleanupExpiredCards() {
        List<String> fileIds = verificationMapper.listExpiredReviewedCardFileIds();
        int removed = 0;
        for (String fileId : fileIds) {
            if (fileService.deletePhysicalFiles(fileId)) {
                removed++;
            }
        }
        if (removed > 0) {
            log.info("expired verification card files removed count={}", removed);
        }
    }
}
