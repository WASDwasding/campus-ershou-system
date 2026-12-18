package com.campus.ershou.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    @NestedConfigurationProperty
    private final Jwt jwt = new Jwt();
    @NestedConfigurationProperty
    private final StudentNo studentNo = new StudentNo();
    @NestedConfigurationProperty
    private final Mail mail = new Mail();
    @NestedConfigurationProperty
    private final Register register = new Register();
    @NestedConfigurationProperty
    private final Login login = new Login();
    @NestedConfigurationProperty
    private final FileStorage file = new FileStorage();
    @NestedConfigurationProperty
    private final Pay pay = new Pay();
    @NestedConfigurationProperty
    private final DevLogin devLogin = new DevLogin();
    @NestedConfigurationProperty
    private final Wx wx = new Wx();
    @NestedConfigurationProperty
    private final Ai ai = new Ai();
    @NestedConfigurationProperty
    private final Book book = new Book();
    @NestedConfigurationProperty
    private final Security security = new Security();

    public Jwt getJwt() {
        return jwt;
    }

    public StudentNo getStudentNo() {
        return studentNo;
    }

    public Mail getMail() {
        return mail;
    }

    public Register getRegister() {
        return register;
    }

    public Login getLogin() {
        return login;
    }

    public FileStorage getFile() {
        return file;
    }

    public Pay getPay() {
        return pay;
    }

    public DevLogin getDevLogin() {
        return devLogin;
    }

    public Wx getWx() {
        return wx;
    }

    public Ai getAi() {
        return ai;
    }

    public Book getBook() {
        return book;
    }

    public Security getSecurity() {
        return security;
    }

    public static class Jwt {
        private String secret = "";
        private Duration userTtl = Duration.ofDays(7);
        private Duration adminTtl = Duration.ofHours(12);

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public Duration getUserTtl() {
            return userTtl;
        }

        public void setUserTtl(Duration userTtl) {
            this.userTtl = userTtl;
        }

        public Duration getAdminTtl() {
            return adminTtl;
        }

        public void setAdminTtl(Duration adminTtl) {
            this.adminTtl = adminTtl;
        }
    }

    public static class StudentNo {
        private String hmacKey = "";

        public String getHmacKey() {
            return hmacKey;
        }

        public void setHmacKey(String hmacKey) {
            this.hmacKey = hmacKey;
        }
    }

    public static class Mail {
        private boolean enabled = false;
        private boolean exposeCode = true;
        private String from = "campus-ershou@localhost";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public boolean isExposeCode() {
            return exposeCode;
        }

        public void setExposeCode(boolean exposeCode) {
            this.exposeCode = exposeCode;
        }

        public String getFrom() {
            return from;
        }

        public void setFrom(String from) {
            this.from = from;
        }
    }

    public static class Register {
        private Duration codeTtl = Duration.ofMinutes(10);
        private Duration setupTokenTtl = Duration.ofMinutes(15);
        private Duration sendCooldown = Duration.ofSeconds(60);
        private int codeAttempts = 5;
        private int ipSendLimitPerMinute = 10;

        public Duration getCodeTtl() {
            return codeTtl;
        }

        public void setCodeTtl(Duration codeTtl) {
            this.codeTtl = codeTtl;
        }

        public Duration getSetupTokenTtl() {
            return setupTokenTtl;
        }

        public void setSetupTokenTtl(Duration setupTokenTtl) {
            this.setupTokenTtl = setupTokenTtl;
        }

        public Duration getSendCooldown() {
            return sendCooldown;
        }

        public void setSendCooldown(Duration sendCooldown) {
            this.sendCooldown = sendCooldown;
        }

        public int getCodeAttempts() {
            return codeAttempts;
        }

        public void setCodeAttempts(int codeAttempts) {
            this.codeAttempts = codeAttempts;
        }

        public int getIpSendLimitPerMinute() {
            return ipSendLimitPerMinute;
        }

        public void setIpSendLimitPerMinute(int ipSendLimitPerMinute) {
            this.ipSendLimitPerMinute = ipSendLimitPerMinute;
        }
    }

    public static class Login {
        private Duration failWindow = Duration.ofMinutes(15);
        private int failLimit = 5;
        private Duration lockTtl = Duration.ofMinutes(15);

        public Duration getFailWindow() {
            return failWindow;
        }

        public void setFailWindow(Duration failWindow) {
            this.failWindow = failWindow;
        }

        public int getFailLimit() {
            return failLimit;
        }

        public void setFailLimit(int failLimit) {
            this.failLimit = failLimit;
        }

        public Duration getLockTtl() {
            return lockTtl;
        }

        public void setLockTtl(Duration lockTtl) {
            this.lockTtl = lockTtl;
        }
    }

    public static class FileStorage {
        private String dir = ".data/files";
        private String signKey = "";
        private String publicBaseUrl = "http://127.0.0.1:8080";
        private Duration privateUrlTtl = Duration.ofMinutes(10);

        public String getDir() {
            return dir;
        }

        public void setDir(String dir) {
            this.dir = dir;
        }

        public String getSignKey() {
            return signKey;
        }

        public void setSignKey(String signKey) {
            this.signKey = signKey;
        }

        public String getPublicBaseUrl() {
            return publicBaseUrl;
        }

        public void setPublicBaseUrl(String publicBaseUrl) {
            this.publicBaseUrl = publicBaseUrl;
        }

        public Duration getPrivateUrlTtl() {
            return privateUrlTtl;
        }

        public void setPrivateUrlTtl(Duration privateUrlTtl) {
            this.privateUrlTtl = privateUrlTtl;
        }
    }

    public static class DevLogin {
        private boolean enabled = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static class Pay {
        private Duration timeout = Duration.ofMinutes(15);
        @NestedConfigurationProperty
        private final Mock mock = new Mock();

        public Duration getTimeout() {
            return timeout;
        }

        public void setTimeout(Duration timeout) {
            this.timeout = timeout;
        }

        public Mock getMock() {
            return mock;
        }
    }

    public static class Mock {
        private String secret = "";

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }
    }

    public static class Wx {
        private String appId = "";
        private String appSecret = "";

        public String getAppId() {
            return appId;
        }

        public void setAppId(String appId) {
            this.appId = appId;
        }

        public String getAppSecret() {
            return appSecret;
        }

        public void setAppSecret(String appSecret) {
            this.appSecret = appSecret;
        }
    }

    public static class Ai {
        private boolean enabled = false;
        private String baseUrl = "";
        private String apiKey = "";
        private String model = "qwen3-vl-plus";
        private Duration timeout = Duration.ofSeconds(10);
        private int draftPerMinute = 5;
        private int quotePerMinute = 10;
        private int bargainPerMinute = 10;
        private Long quoteQuotaExemptUserId;

        public Long getQuoteQuotaExemptUserId() {
            return quoteQuotaExemptUserId;
        }

        public void setQuoteQuotaExemptUserId(Long quoteQuotaExemptUserId) {
            this.quoteQuotaExemptUserId = quoteQuotaExemptUserId;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public Duration getTimeout() {
            return timeout;
        }

        public void setTimeout(Duration timeout) {
            this.timeout = timeout;
        }

        public int getDraftPerMinute() {
            return draftPerMinute;
        }

        public void setDraftPerMinute(int draftPerMinute) {
            this.draftPerMinute = draftPerMinute;
        }

        public int getQuotePerMinute() {
            return quotePerMinute;
        }

        public void setQuotePerMinute(int quotePerMinute) {
            this.quotePerMinute = quotePerMinute;
        }

        public int getBargainPerMinute() {
            return bargainPerMinute;
        }

        public void setBargainPerMinute(int bargainPerMinute) {
            this.bargainPerMinute = bargainPerMinute;
        }
    }

    public static class Book {
        private boolean sync = false;

        public boolean isSync() {
            return sync;
        }

        public void setSync(boolean sync) {
            this.sync = sync;
        }
    }

    public static class Security {
        private List<String> allowedOriginPatterns = List.of(
                "https://simpleyi.site",
                "http://127.0.0.1:8080"
        );

        public List<String> getAllowedOriginPatterns() {
            return allowedOriginPatterns;
        }

        public void setAllowedOriginPatterns(List<String> allowedOriginPatterns) {
            this.allowedOriginPatterns = allowedOriginPatterns;
        }
    }
}
