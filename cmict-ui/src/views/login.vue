<template>
  <div class="login-container">
    <!-- 浮动装饰元素 -->
    <div class="floating-shape shape-1"></div>
    <div class="floating-shape shape-2"></div>
    <div class="floating-shape shape-3"></div>
    <div class="floating-shape shape-4"></div>

    <div class="login-form-wrapper">
      <div class="login-brand">
        <div class="login-logo">
          <img src="/favicon.ico" alt="logo" class="logo-img" />
        </div>
        <h3 class="login-title">{{ title }}</h3>
      </div>
      <el-form ref="loginForm" :model="loginForm" :rules="loginRules" class="login-form">
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            type="text"
            auto-complete="off"
            placeholder="用户名"
            @keyup.enter.native="handleLogin"
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            auto-complete="off"
            placeholder="密码"
            @keyup.enter.native="handleLogin"
          />
        </el-form-item>
        <el-form-item prop="code" v-if="captchaEnabled">
          <div class="code-wrapper">
            <el-input
              v-model="loginForm.code"
              auto-complete="off"
              placeholder="验证码"
              @keyup.enter.native="handleLogin"
            />
            <img :src="codeUrl" @click="getCode" class="login-code-img"/>
          </div>
        </el-form-item>
        <div class="login-agreement">
          <span>使用即代表您已阅读并同意</span>
          <a href="#" class="agreement-link">服务协议</a>
          <span>和</span>
          <a href="#" class="agreement-link">隐私协议</a>
        </div>
        <el-form-item>
          <el-button
            :loading="loading"
            type="primary"
            class="login-btn"
            @click.native.prevent="handleLogin"
          >
            <span v-if="!loading">登录</span>
            <span v-else>登录中...</span>
          </el-button>
        </el-form-item>
      </el-form>
      <div class="login-footer">
        <a href="#" class="contact-link">无法登录，点击联系</a>
      </div>
    </div>
  </div>
</template>

<script>
import { getCodeImg } from "@/api/login"
import Cookies from "js-cookie"
import { encrypt, decrypt } from '@/utils/jsencrypt'
import defaultSettings from '@/settings'

export default {
  name: "Login",
  data() {
    return {
      title: process.env.VUE_APP_TITLE,
      footerContent: defaultSettings.footerContent,
      codeUrl: "",
      loginForm: {
        username: "admin",
        password: "admin123",
        rememberMe: false,
        code: "",
        uuid: ""
      },
      loginRules: {
        username: [
          { required: true, trigger: "blur", message: "请输入您的账号" }
        ],
        password: [
          { required: true, trigger: "blur", message: "请输入您的密码" }
        ],
        code: [{ required: true, trigger: "change", message: "请输入验证码" }]
      },
      loading: false,
      captchaEnabled: true,
      register: false,
      redirect: undefined
    }
  },
  watch: {
    $route: {
      handler: function(route) {
        this.redirect = route.query && route.query.redirect
      },
      immediate: true
    }
  },
  created() {
    this.getCode()
    this.getCookie()
  },
  methods: {
    getCode() {
      getCodeImg().then(res => {
        this.captchaEnabled = res.captchaEnabled === undefined ? true : res.captchaEnabled
        if (this.captchaEnabled) {
          this.codeUrl = "data:image/gif;base64," + res.img
          this.loginForm.uuid = res.uuid
        }
      })
    },
    getCookie() {
      const username = Cookies.get("username")
      const password = Cookies.get("password")
      const rememberMe = Cookies.get('rememberMe')
      this.loginForm = {
        username: username === undefined ? this.loginForm.username : username,
        password: password === undefined ? this.loginForm.password : decrypt(password),
        rememberMe: rememberMe === undefined ? false : Boolean(rememberMe)
      }
    },
    handleLogin() {
      this.$refs.loginForm.validate(valid => {
        if (valid) {
          this.loading = true
          if (this.loginForm.rememberMe) {
            Cookies.set("username", this.loginForm.username, { expires: 30 })
            Cookies.set("password", encrypt(this.loginForm.password), { expires: 30 })
            Cookies.set('rememberMe', this.loginForm.rememberMe, { expires: 30 })
          } else {
            Cookies.remove("username")
            Cookies.remove("password")
            Cookies.remove('rememberMe')
          }
          this.$store.dispatch("Login", this.loginForm).then(() => {
            this.$router.push({ path: this.redirect || "/" }).catch(()=>{})
          }).catch(() => {
            this.loading = false
            if (this.captchaEnabled) {
              this.getCode()
            }
          })
        }
      })
    }
  }
}
</script>

<style rel="stylesheet/scss" lang="scss" scoped>
.login-container {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  overflow: hidden;
  background: linear-gradient(180deg, #dbeafe 0%, #eff6ff 50%, #ffffff 100%);
  position: relative;

  /* 网格背景 */
  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background-image:
      linear-gradient(rgba(51, 112, 255, 0.06) 1px, transparent 1px),
      linear-gradient(90deg, rgba(51, 112, 255, 0.06) 1px, transparent 1px);
    background-size: 50px 50px;
    pointer-events: none;
  }
}

/* 浮动装饰元素 */
.floating-shape {
  position: absolute;
  border-radius: 16px;
  opacity: 0.5;
  pointer-events: none;
  z-index: 0;
}

.shape-1 {
  width: 80px;
  height: 80px;
  background: linear-gradient(135deg, #3370FF 0%, #6694ff 100%);
  top: 15%;
  left: 10%;
  animation: float 6s ease-in-out infinite;
}

.shape-2 {
  width: 60px;
  height: 60px;
  background: linear-gradient(135deg, #85b5ff 0%, #3370FF 100%);
  top: 60%;
  left: 8%;
  animation: float 8s ease-in-out infinite 1s;
}

.shape-3 {
  width: 70px;
  height: 70px;
  background: linear-gradient(135deg, #6694ff 0%, #a8c5ff 100%);
  top: 20%;
  right: 12%;
  animation: float 7s ease-in-out infinite 0.5s;
}

.shape-4 {
  width: 50px;
  height: 50px;
  background: linear-gradient(135deg, #a8c5ff 0%, #3370FF 100%);
  top: 65%;
  right: 10%;
  animation: float 9s ease-in-out infinite 2s;
}

@keyframes float {
  0%, 100% {
    transform: translateY(0) rotate(0deg);
  }
  50% {
    transform: translateY(-20px) rotate(5deg);
  }
}

.login-form-wrapper {
  width: 100%;
  max-width: 420px;
  padding: 60px 48px 48px;
  background: #ffffff;
  border-radius: 16px;
  box-shadow:
    0 4px 6px -1px rgba(0, 0, 0, 0.05),
    0 10px 15px -3px rgba(0, 0, 0, 0.05),
    0 0 0 1px rgba(0, 0, 0, 0.02);
  z-index: 1;
  position: relative;
}

.login-brand {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  margin-bottom: 48px;
}

.login-logo {
  width: 40px;
  height: 40px;

  .logo-img {
    width: 100%;
    height: 100%;
    object-fit: contain;
  }
}

.login-title {
  font-size: 24px;
  font-weight: 600;
  color: #1d2129;
  margin: 0;
}

.login-form {
  .el-form-item {
    margin-bottom: 20px;
  }

  .el-input {
    height: 44px;

    ::v-deep .el-input__inner {
      height: 44px;
      line-height: 44px;
      border-radius: 8px;
      border: 1px solid #e5e6eb;
      padding-left: 16px;
      font-size: 14px;
      color: #1d2129;
      background: #f7f8fa;
      transition: all 0.2s;

      &::placeholder {
        color: #86909c;
      }

      &:focus {
        border-color: #3370FF;
        background: #ffffff;
        box-shadow: 0 0 0 3px rgba(51, 112, 255, 0.08);
      }
    }

    ::v-deep .el-input__prefix {
      display: none;
    }
  }
}

.code-wrapper {
  display: flex;
  gap: 12px;

  .el-input {
    flex: 1;
  }
}

.login-code-img {
  height: 44px;
  border-radius: 8px;
  cursor: pointer;
  border: 1px solid #e5e6eb;
}

.login-agreement {
  text-align: center;
  font-size: 12px;
  color: #86909c;
  margin-bottom: 24px;
  line-height: 1.5;

  .agreement-link {
    color: #3370FF;
    text-decoration: none;
    margin: 0 2px;

    &:hover {
      text-decoration: underline;
    }
  }
}

.login-btn {
  width: 100%;
  height: 44px;
  border-radius: 8px;
  font-size: 15px;
  font-weight: 500;
  background: #3370FF;
  border: none;
  transition: all 0.2s;

  &:hover {
    background: #285fdb;
    transform: translateY(-1px);
    box-shadow: 0 4px 12px rgba(51, 112, 255, 0.25);
  }

  &:active {
    transform: translateY(0);
  }
}

.login-footer {
  margin-top: 32px;
  text-align: center;

  .contact-link {
    color: #3370FF;
    font-size: 13px;
    text-decoration: none;

    &:hover {
      text-decoration: underline;
    }
  }
}
</style>
