package com.kris.memory.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 阿里云短信服务配置
 *
 * 对应 application.properties 里的 aliyun.sms.*
 */
@Configuration
@ConfigurationProperties(prefix = "aliyun.sms")
public class AliyunSmsProperties {

    /** 是否启用真实短信发送。false 时走开发模式（控制台打印验证码） */
    private boolean enabled = false;

    /** TODO: 阿里云 AccessKey ID */
    private String accessKeyId = "";

    /** TODO: 阿里云 AccessKey Secret */
    private String accessKeySecret = "";

    /** TODO: 短信签名（如"超级记忆"） */
    private String signName = "";

    /** TODO: 短信模板 CODE，如 "SMS_123456789"，模板内容需含 ${code} */
    private String templateCode = "";

    /** 阿里云短信 API 接入点，默认 dysmsapi.aliyuncs.com */
    private String endpoint = "dysmsapi.aliyuncs.com";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getAccessKeyId() {
        return accessKeyId;
    }

    public void setAccessKeyId(String accessKeyId) {
        this.accessKeyId = accessKeyId;
    }

    public String getAccessKeySecret() {
        return accessKeySecret;
    }

    public void setAccessKeySecret(String accessKeySecret) {
        this.accessKeySecret = accessKeySecret;
    }

    public String getSignName() {
        return signName;
    }

    public void setSignName(String signName) {
        this.signName = signName;
    }

    public String getTemplateCode() {
        return templateCode;
    }

    public void setTemplateCode(String templateCode) {
        this.templateCode = templateCode;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }
}
