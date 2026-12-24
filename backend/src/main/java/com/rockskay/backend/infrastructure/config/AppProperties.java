package com.rockskay.backend.infrastructure.config;

import com.rockskay.backend.otp.constants.OtpPurpose;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Otp otp = new Otp();
    private Mail mail = new Mail();
    private Storage storage = new Storage();
    private RateLimit rateLimit = new RateLimit();
    private LoginLockout loginLockout = new LoginLockout();
    private ResumeParser resumeParser = new ResumeParser();


    @Getter
    @Setter
    public static class Jwt {

        private String secret;
        private long accessTokenExpiresInMins;
        private long refreshTokenExpiresInMins;
        private String issuer;
    }

    @Getter
    @Setter
    public static class Otp {

        private int length = 6;

        private Map<OtpPurpose, OtpPolicy> policies =
                new EnumMap<>(OtpPurpose.class);
    }

    @Getter
    @Setter
    public static class OtpPolicy {

        private Duration ttl;
        private Duration resendCooldown;
        private int maxAttempts;

        private int maxRequests;
        private Duration requestWindow;
    }

    @Getter
    @Setter
    public static class Mail {

        private String from;
    }

    @Getter
    @Setter
    public static class Storage {

        private String localDir = "./uploads/resumes";
        private long maxFileSizeBytes = 5 * 1024 * 1024;
        private Duration downloadTokenTtl = Duration.ofSeconds(60);
    }

    @Getter
    @Setter
    public static class RateLimit {

        private boolean enabled = true;
        private long authMaxRequests = 10;
        private Duration authWindow = Duration.ofMinutes(1);
        private long uploadMaxRequests = 10;
        private Duration uploadWindow = Duration.ofMinutes(1);
        private long generalMaxRequests = 120;
        private Duration generalWindow = Duration.ofMinutes(1);
    }

    @Getter
    @Setter
    public static class LoginLockout {

        private int maxFailedAttempts = 5;
        private Duration lockDuration = Duration.ofMinutes(15);
    }

    @Getter
    @Setter
    public static class ResumeParser {

        private boolean enabled = true;
        private String geminiApiKey = "";
        private String geminiModel = "gemini-2.0-flash";
        private Duration timeout = Duration.ofSeconds(12);
    }
}