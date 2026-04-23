package com.kris.memory.controller;

import com.kris.memory.service.SmsCodeStore;
import com.kris.memory.service.SmsService;
import com.kris.memory.util.ValidationUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 短信验证码接口
 */
@RestController
@RequestMapping("/api/auth/sms")
public class SmsController {

    @Autowired
    private SmsService smsService;

    /**
     * 发送短信验证码
     *
     * 请求：POST /api/auth/sms/send?phone=13800138000
     * 响应：
     *   成功: {"code":200,"message":"验证码已发送"}
     *   频率限制: {"code":429,"message":"请求过于频繁，请 45 秒后重试"}
     *   手机号错: {"code":400,"message":"手机号格式不正确"}
     *   内部错误: {"code":500,"message":"发送失败: ..."}
     */
    @PostMapping("/send")
    public Map<String, Object> send(@RequestParam String phone) {
        Map<String, Object> result = new HashMap<>();
        if (!ValidationUtil.isValidPhone(phone)) {
            result.put("code", 400);
            result.put("message", "手机号格式不正确");
            return result;
        }
        try {
            SmsCodeStore.SaveResult r = smsService.sendCode(phone);
            if (!r.isSuccess()) {
                result.put("code", 429);
                result.put("message", "请求过于频繁，请 " + r.getRetryAfterSeconds() + " 秒后重试");
                return result;
            }
            result.put("code", 200);
            result.put("message", "验证码已发送");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "发送失败: " + e.getMessage());
        }
        return result;
    }
}
