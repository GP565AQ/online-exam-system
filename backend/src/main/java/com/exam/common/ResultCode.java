package com.exam.common;

import lombok.Getter;

/**
 * 业务状态码
 */
@Getter
public enum ResultCode {
    SUCCESS(200, "成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "重复操作或资源冲突"),
    INTERNAL_ERROR(500, "服务器内部错误"),

    // 业务错误码
    USER_NOT_FOUND(1001, "用户不存在"),
    PASSWORD_ERROR(1002, "密码错误"),
    ACCOUNT_DISABLED(1003, "账号已禁用"),
    TOKEN_INVALID(1004, "令牌无效"),
    QUESTION_NOT_FOUND(2001, "题目不存在"),
    PAPER_NOT_FOUND(2002, "试卷不存在"),
    EXAM_NOT_FOUND(2003, "考试不存在"),
    EXAM_NOT_STARTED(2004, "考试未开始"),
    EXAM_ENDED(2005, "考试已结束"),
    EXAM_DUPLICATE(2006, "不可重复开考"),
    EXAM_SUBMITTED(2007, "试卷已提交"),
    ANSWER_SAVE_FAILED(2008, "答案保存失败"),
    SCORE_BOUNDARY_ERROR(2009, "分数越界"),
    EXAM_ATTEMPT_LIMIT(2010, "答题机会已用完");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
