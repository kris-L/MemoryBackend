package com.kris.memory.service;

import com.aliyun.dysmsapi20170525.Client;
import com.aliyun.dysmsapi20170525.models.SendSmsRequest;
import com.aliyun.dysmsapi20170525.models.SendSmsResponse;
import com.aliyun.teaopenapi.models.Config;
import com.kris.memory.config.AliyunSmsProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

/**
 * 短信验证码服务
 *
 * - 生成 6 位随机验证码
 * - 调用阿里云短信 API 发送
 * - 如果 aliyun.sms.enabled=false，则走"开发模式"，只打印日志不真发短信
 */
@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);

    private final SecureRandom random = new SecureRandom();

    @Autowired
    private AliyunSmsProperties smsProperties;

    @Autowired
    private SmsCodeStore smsCodeStore;

    /**
     * 发送验证码
     */
    public SmsCodeStore.SaveResult sendCode(String phone) {
        String code = generateCode();

        // 先做频率限制检查
        SmsCodeStore.SaveResult saveResult = smsCodeStore.save(phone, code);
        if (!saveResult.isSuccess()) {
            return saveResult;
        }

        // 真正调用阿里云 API
        if (smsProperties.isEnabled()) {
            try {
                sendViaAliyun(phone, code);
                log.info("短信发送成功 phone={}", mask(phone));
            } catch (Exception e) {
                log.error("短信发送失败 phone={} err={}", mask(phone), e.getMessage(), e);
                throw new RuntimeException("短信发送失败: " + e.getMessage(), e);
            }
        } else {
            // 开发模式：不真发短信，打印到日志方便联调
            log.warn("[开发模式] 未开启阿里云短信，跳过真实发送。phone={} code={}", mask(phone), code);
        }

        return saveResult;
    }

    private String generateCode() {
        int n = random.nextInt(1000000);
        return String.format("%06d", n);
    }

    private void sendViaAliyun(String phone, String code) throws Exception {
        Config config = new Config()
                .setAccessKeyId(smsProperties.getAccessKeyId())
                .setAccessKeySecret(smsProperties.getAccessKeySecret());
        config.endpoint = smsProperties.getEndpoint();

        Client client = new Client(config);
        SendSmsRequest req = new SendSmsRequest()
                .setPhoneNumbers(phone)
                .setSignName(smsProperties.getSignName())
                .setTemplateCode(smsProperties.getTemplateCode())
                .setTemplateParam("{\"code\":\"" + code + "\"}");

        SendSmsResponse resp = client.sendSms(req);
        if (resp.getBody() == null || !"OK".equals(resp.getBody().getCode())) {
            String msg = resp.getBody() == null ? "无响应体" : resp.getBody().getMessage();
            throw new RuntimeException("阿里云返回失败: " + msg);
        }
    }

    /**
     * 脱敏日志：138****5678
     */
    private String mask(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
