<template>
  <div class="home-container">
    <!-- 欢迎区域 -->
    <div class="welcome-section">
      <div class="welcome-content">
        <div class="welcome-text">
          <h1 class="welcome-title">欢迎使用指标数据管理系统</h1>
          <p class="welcome-subtitle">AI赋能 + 安全可控的指标管理体系</p>
        </div>
        <div class="welcome-stats">
          <div class="stat-item">
            <div class="stat-number">v{{ version }}</div>
            <div class="stat-label">当前版本</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 快捷功能 -->
    <div class="quick-actions">
      <div class="section-title">
        <span class="title-text">快捷功能</span>
      </div>
      <el-row :gutter="16">
        <el-col :xs="12" :sm="8" :md="6" :lg="4" v-for="(item, index) in quickActions" :key="index">
          <div class="action-card" @click="handleAction(item)">
            <div class="action-icon" :style="{ background: item.color }">
              <i :class="item.icon"></i>
            </div>
            <div class="action-name">{{ item.name }}</div>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- 主要内容区域 -->
    <el-row :gutter="16" class="main-content">
      <!-- 每日标语 -->
      <el-col :xs="24" :sm="24" :md="12" :lg="8">
        <div class="content-card slogan-card">
          <div class="card-header">
            <span class="card-title">每日标语</span>
          </div>
          <div class="card-body">
            <div class="slogan-content">
              <i class="el-icon-quote-left"></i>
              <p class="slogan-text">人先存在，然后才赋予自己意义。</p>
            </div>
          </div>
        </div>
      </el-col>

      <!-- 联系信息 -->
      <el-col :xs="24" :sm="24" :md="12" :lg="8">
        <div class="content-card">
          <div class="card-header">
            <span class="card-title">联系信息</span>
          </div>
          <div class="card-body">
            <div class="contact-item">
              <i class="el-icon-message"></i>
              <span>邮箱：contact@example.com</span>
            </div>
            <div class="contact-item">
              <i class="el-icon-chat-dot-round"></i>
              <span>微信：敬请期待</span>
            </div>
            <div class="contact-item">
              <i class="el-icon-phone"></i>
              <span>电话：敬请期待</span>
            </div>
          </div>
        </div>
      </el-col>

      <!-- 技术栈 -->
      <el-col :xs="24" :sm="24" :md="24" :lg="8">
        <div class="content-card">
          <div class="card-header">
            <span class="card-title">技术栈</span>
          </div>
          <div class="card-body">
            <div class="tech-section">
              <div class="tech-title">后端</div>
              <div class="tech-tags">
                <span class="tech-tag backend">SpringBoot</span>
                <span class="tech-tag backend">MyBatis</span>
                <span class="tech-tag backend">JWT</span>
                <span class="tech-tag backend">Redis</span>
              </div>
            </div>
            <div class="tech-section">
              <div class="tech-title">前端</div>
              <div class="tech-tags">
                <span class="tech-tag frontend">Vue</span>
                <span class="tech-tag frontend">Element UI</span>
                <span class="tech-tag frontend">Axios</span>
                <span class="tech-tag frontend">Vuex</span>
              </div>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script>
export default {
  name: "Index",
  data() {
    return {
      version: "1.0.0",
      quickActions: [
        { name: '用户管理', icon: 'el-icon-user', color: 'linear-gradient(135deg, #5b8def 0%, #36cfc9 100%)', route: '/system/user' },
        { name: '角色管理', icon: 'el-icon-s-custom', color: 'linear-gradient(135deg, #f759ab 0%, #ffa940 100%)', route: '/system/role' },
        { name: '菜单管理', icon: 'el-icon-menu', color: 'linear-gradient(135deg, #36cfc9 0%, #52c41a 100%)', route: '/system/menu' },
        { name: '系统监控', icon: 'el-icon-monitor', color: 'linear-gradient(135deg, #ffa940 0%, #ff7875 100%)', route: '/monitor/online' },
        { name: '定时任务', icon: 'el-icon-time', color: 'linear-gradient(135deg, #b37feb 0%, #5b8def 100%)', route: '/monitor/job' },
        { name: '代码生成', icon: 'el-icon-document', color: 'linear-gradient(135deg, #36cfc9 0%, #b37feb 100%)', route: '/tool/gen' }
      ]
    }
  },
  methods: {
    handleAction(item) {
      if (item.route) {
        this.$router.push(item.route).catch(() => {})
      }
    }
  }
}
</script>

<style scoped lang="scss">
.home-container {
  padding: 20px;
  background: #f5f7fa;
  min-height: calc(100vh - 84px);
}

// 欢迎区域
.welcome-section {
  background: linear-gradient(135deg, #5b8def 0%, #36cfc9 100%);
  border-radius: 16px;
  padding: 32px;
  margin-bottom: 20px;
  color: #fff;

  .welcome-content {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .welcome-title {
    font-size: 28px;
    font-weight: 600;
    margin-bottom: 8px;
  }

  .welcome-subtitle {
    font-size: 16px;
    opacity: 0.9;
  }

  .welcome-stats {
    display: flex;
    gap: 32px;
  }

  .stat-item {
    text-align: center;
  }

  .stat-number {
    font-size: 24px;
    font-weight: 600;
  }

  .stat-label {
    font-size: 14px;
    opacity: 0.8;
    margin-top: 4px;
  }
}

// 快捷功能
.quick-actions {
  margin-bottom: 20px;

  .section-title {
    margin-bottom: 16px;
  }

  .title-text {
    font-size: 16px;
    font-weight: 600;
    color: #303133;
    padding-left: 12px;
    border-left: 3px solid #5b8def;
  }

  .action-card {
    background: #fff;
    border-radius: 12px;
    padding: 20px;
    text-align: center;
    cursor: pointer;
    transition: all 0.3s;
    border: 1px solid #e8e8e8;

    &:hover {
      transform: translateY(-4px);
      box-shadow: 0 8px 24px rgba(91, 141, 239, 0.15);
      border-color: transparent;
    }

    .action-icon {
      width: 48px;
      height: 48px;
      border-radius: 12px;
      display: flex;
      align-items: center;
      justify-content: center;
      margin: 0 auto 12px;

      i {
        font-size: 24px;
        color: #fff;
      }
    }

    .action-name {
      font-size: 14px;
      color: #606266;
      font-weight: 500;
    }
  }
}

// 主要内容
.main-content {
  .content-card {
    background: #fff;
    border-radius: 12px;
    padding: 20px;
    margin-bottom: 16px;
    border: 1px solid #e8e8e8;

    .card-header {
      margin-bottom: 16px;

      .card-title {
        font-size: 16px;
        font-weight: 600;
        color: #303133;
        padding-left: 12px;
        border-left: 3px solid #5b8def;
      }
    }

    .card-body {
      color: #606266;
    }
  }
}

// 标语卡片
.slogan-card {
  .slogan-content {
    text-align: center;
    padding: 20px 0;

    i {
      font-size: 24px;
      color: #5b8def;
      opacity: 0.5;
    }

    .slogan-text {
      font-size: 18px;
      font-weight: 500;
      color: #303133;
      margin-top: 16px;
      line-height: 1.8;
      font-style: italic;
    }
  }
}

// 联系信息
.contact-item {
  display: flex;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid #f5f7fa;

  &:last-child {
    border-bottom: none;
  }

  i {
    font-size: 18px;
    color: #5b8def;
    margin-right: 12px;
    width: 24px;
  }

  span {
    color: #606266;
  }
}

// 技术栈
.tech-section {
  margin-bottom: 16px;

  &:last-child {
    margin-bottom: 0;
  }

  .tech-title {
    font-size: 14px;
    color: #909399;
    margin-bottom: 8px;
  }

  .tech-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .tech-tag {
    padding: 4px 12px;
    border-radius: 4px;
    font-size: 12px;
    color: #fff;

    &.backend {
      background: linear-gradient(135deg, #5b8def 0%, #36cfc9 100%);
    }

    &.frontend {
      background: linear-gradient(135deg, #f759ab 0%, #ffa940 100%);
    }
  }
}

@media screen and (max-width: 768px) {
  .welcome-content {
    flex-direction: column;
    text-align: center;
  }

  .welcome-stats {
    margin-top: 20px;
  }
}
</style>
