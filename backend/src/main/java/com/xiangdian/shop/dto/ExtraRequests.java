package com.xiangdian.shop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class ExtraRequests {

    private ExtraRequests() {
    }

    public static class LoginRequest {
        @NotBlank(message = "请输入用户名或手机号")
        private String account;
        @NotBlank(message = "请输入登录密码")
        private String password;

        public String getAccount() { return account; }
        public void setAccount(String account) { this.account = account; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class RegisterRequest {
        @NotBlank(message = "用户名不能为空")
        @Size(min = 2, max = 40, message = "用户名长度为 2-40 个字符")
        private String username;
        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 40, message = "密码长度需在 6-40 位之间")
        private String password;
        @NotBlank(message = "昵称不能为空")
        @Size(min = 1, max = 50, message = "昵称长度为 1-50 个字符")
        private String nickname;
        @NotBlank(message = "手机号不能为空")
        @Pattern(regexp = "^1\\d{10}$", message = "手机号须为以 1 开头的 11 位数字")
        private String phone;
        private String avatar = "😺";

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getNickname() { return nickname; }
        public void setNickname(String nickname) { this.nickname = nickname; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getAvatar() { return avatar; }
        public void setAvatar(String avatar) { this.avatar = avatar; }
    }

    public static class ProfileUpdateRequest {
        @NotBlank(message = "昵称不能为空")
        @Size(min = 1, max = 50, message = "昵称长度为 1-50 个字符")
        private String nickname;
        @NotBlank(message = "手机号不能为空")
        @Pattern(regexp = "^1\\d{10}$", message = "手机号须为以 1 开头的 11 位数字")
        private String phone;
        private String avatar = "😺";
        @Size(min = 6, max = 40, message = "新密码长度需在 6-40 位之间")
        private String newPassword;

        public String getNickname() { return nickname; }
        public void setNickname(String nickname) { this.nickname = nickname; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getAvatar() { return avatar; }
        public void setAvatar(String avatar) { this.avatar = avatar; }
        public String getNewPassword() { return newPassword; }
        public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    }

    public static class AddressRequest {
        @NotBlank(message = "收件人不能为空")
        @Size(min = 1, max = 30, message = "收件人长度需在 1-30 字之间")
        private String recipient;
        @NotBlank(message = "手机号不能为空")
        @Pattern(regexp = "^1\\d{10}$", message = "手机号须为以 1 开头的 11 位数字")
        private String phone;
        @NotBlank(message = "详细地址不能为空")
        @Size(min = 5, max = 120, message = "详细地址长度需在 5-120 字之间")
        private String address;
        @Size(max = 20, message = "标签最多 20 字")
        private String tag = "常用";
        private Boolean isDefault = false;

        public String getRecipient() { return recipient; }
        public void setRecipient(String recipient) { this.recipient = recipient; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
        public String getTag() { return tag; }
        public void setTag(String tag) { this.tag = tag; }
        public Boolean getIsDefault() { return isDefault; }
        public void setIsDefault(Boolean isDefault) { this.isDefault = isDefault; }
    }

    public static class RefundApplyRequest {
        @NotBlank(message = "请填写退款原因")
        @Size(min = 2, max = 200, message = "退款原因需在 2-200 字之间")
        private String reason;

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class RefundDecisionRequest {
        @NotBlank(message = "请指定审核决定：APPROVE 或 REJECT")
        private String action;
        @Size(max = 200, message = "审核备注最多 200 字")
        private String remark;

        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }
        public String getRemark() { return remark; }
        public void setRemark(String remark) { this.remark = remark; }
    }
}
