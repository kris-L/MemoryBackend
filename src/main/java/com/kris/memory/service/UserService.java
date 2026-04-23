package com.kris.memory.service;

import com.kris.memory.entity.User;
import com.kris.memory.mapper.ExamRecordMapper;
import com.kris.memory.mapper.UserMapper;
import com.kris.memory.util.PasswordUtil;
import com.kris.memory.util.TokenUtil;
import com.kris.memory.util.ValidationUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ExamRecordMapper examRecordMapper;

    @Autowired
    private SmsCodeStore smsCodeStore;

    @Transactional
    public boolean register(String nickname, String phone, String email, String code, String password) {
        // 1. 至少提供一个联系方式
        if (phone == null && email == null) {
            throw new IllegalArgumentException("手机号和邮箱不能同时为空");
        }
        // 2. 格式校验
        if (phone != null && !ValidationUtil.isValidPhone(phone)) {
            throw new IllegalArgumentException("手机号格式不正确");
        }
        if (email != null && !ValidationUtil.isValidEmail(email)) {
            throw new IllegalArgumentException("邮箱格式不正确");
        }
        if (!ValidationUtil.isValidNickname(nickname)) {
            throw new IllegalArgumentException("昵称格式不正确（1-50位字符）");
        }
        if (!ValidationUtil.isValidPassword(password)) {
            throw new IllegalArgumentException("密码长度至少8位");
        }

        // 3. 手机号注册必须校验短信验证码
        if (phone != null) {
            if (code == null || code.isEmpty()) {
                throw new IllegalArgumentException("请输入短信验证码");
            }
            if (!smsCodeStore.verify(phone, code)) {
                throw new IllegalArgumentException("验证码错误或已过期");
            }
        }

        // 4. 唯一性校验
        if (userMapper.findByNickname(nickname) != null) {
            throw new IllegalArgumentException("昵称已被使用");
        }
        if (phone != null && userMapper.findByPhone(phone) != null) {
            throw new IllegalArgumentException("手机号已被注册");
        }
        if (email != null && userMapper.findByEmail(email) != null) {
            throw new IllegalArgumentException("邮箱已被注册");
        }

        // 5. 创建用户
        User user = new User();
        user.setNickname(nickname);
        user.setPhone(phone);
        user.setEmail(email);
        user.setPassword(PasswordUtil.encode(password));

        return userMapper.insert(user) > 0;
    }

    public String login(String account, String password) {
        if (account == null || password == null) {
            return null;
        }
        User user = null;
        if (account.contains("@")) {
            user = userMapper.findByEmail(account);
        } else {
            user = userMapper.findByPhone(account);
        }
        if (user != null && PasswordUtil.matches(password, user.getPassword())) {
            String token = TokenUtil.generateToken();
            userMapper.updateToken(user.getId(), token);
            return token;
        }
        return null;
    }

    public User getUserByToken(String token) {
        return userMapper.findByToken(token);
    }

    @Transactional
    public boolean deleteAccount(Integer userId) {
        // 先删除考试记录，再删除用户
        examRecordMapper.deleteByUserId(userId);
        return userMapper.deleteById(userId) > 0;
    }
}