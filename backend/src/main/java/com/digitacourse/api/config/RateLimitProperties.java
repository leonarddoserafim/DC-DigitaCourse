package com.digitacourse.api.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security.rate-limit")
public class RateLimitProperties {

    private boolean enabled = true;
    private int windowSeconds = 60;
    private int loginPerIp = 20;
    private int loginPerAccount = 8;
    private int signupPerIp = 10;
    private int forgotPerIp = 8;
    private int resetPerIp = 10;
    private int verifyPerIp = 20;
    private int demoPerIp = 10;
    private int refreshPerIp = 60;
    private int loginFailureThreshold = 5;
    private int loginFailureWindowSeconds = 900;
    private List<Integer> loginBackoffSeconds = List.of(30, 120, 600);

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getWindowSeconds() {
        return windowSeconds;
    }

    public void setWindowSeconds(int windowSeconds) {
        this.windowSeconds = windowSeconds;
    }

    public int getLoginPerIp() {
        return loginPerIp;
    }

    public void setLoginPerIp(int loginPerIp) {
        this.loginPerIp = loginPerIp;
    }

    public int getLoginPerAccount() {
        return loginPerAccount;
    }

    public void setLoginPerAccount(int loginPerAccount) {
        this.loginPerAccount = loginPerAccount;
    }

    public int getSignupPerIp() {
        return signupPerIp;
    }

    public void setSignupPerIp(int signupPerIp) {
        this.signupPerIp = signupPerIp;
    }

    public int getForgotPerIp() {
        return forgotPerIp;
    }

    public void setForgotPerIp(int forgotPerIp) {
        this.forgotPerIp = forgotPerIp;
    }

    public int getResetPerIp() {
        return resetPerIp;
    }

    public void setResetPerIp(int resetPerIp) {
        this.resetPerIp = resetPerIp;
    }

    public int getVerifyPerIp() {
        return verifyPerIp;
    }

    public void setVerifyPerIp(int verifyPerIp) {
        this.verifyPerIp = verifyPerIp;
    }

    public int getDemoPerIp() {
        return demoPerIp;
    }

    public void setDemoPerIp(int demoPerIp) {
        this.demoPerIp = demoPerIp;
    }

    public int getRefreshPerIp() {
        return refreshPerIp;
    }

    public void setRefreshPerIp(int refreshPerIp) {
        this.refreshPerIp = refreshPerIp;
    }

    public int getLoginFailureThreshold() {
        return loginFailureThreshold;
    }

    public void setLoginFailureThreshold(int loginFailureThreshold) {
        this.loginFailureThreshold = loginFailureThreshold;
    }

    public int getLoginFailureWindowSeconds() {
        return loginFailureWindowSeconds;
    }

    public void setLoginFailureWindowSeconds(int loginFailureWindowSeconds) {
        this.loginFailureWindowSeconds = loginFailureWindowSeconds;
    }

    public List<Integer> getLoginBackoffSeconds() {
        return loginBackoffSeconds;
    }

    public void setLoginBackoffSeconds(List<Integer> loginBackoffSeconds) {
        this.loginBackoffSeconds = loginBackoffSeconds;
    }
}
