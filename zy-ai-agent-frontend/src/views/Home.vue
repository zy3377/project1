<template>
  <div class="home-container">
    <div class="header">
      <div class="logo-section">
        <div class="logo-icon">📋</div>
        <h1 class="main-title">企业智能文档管理平台</h1>
      </div>
      <p class="subtitle">AI驱动的新一代企业文档智能处理解决方案</p>
      <div class="title-divider"></div>
    </div>

    <div class="core-feature-section">
      <div class="core-badge">⭐ 核心功能</div>
      <div class="app-card core-card" @click="navigateTo('/document-assistant')">
        <div class="core-glow"></div>
        <div class="card-header">
          <div class="app-icon document-assistant-icon">📚</div>
          <div class="card-title-section">
            <h2 class="card-title">企业智能文档助手</h2>
            <div class="card-tag">AI核心应用</div>
          </div>
        </div>
        <p class="card-description">基于RAG技术的智能文档检索与总结系统，支持语义搜索、多文档关联分析，帮助您快速从海量企业文档中获取精准答案。</p>
        <div class="feature-tags">
          <span class="feature-tag">智能检索</span>
          <span class="feature-tag">文档总结</span>
          <span class="feature-tag">语义理解</span>
          <span class="feature-tag">知识图谱</span>
        </div>
        <div class="card-button primary-button">
          <span>立即体验</span>
          <span class="arrow">→</span>
        </div>
      </div>
    </div>

    <div class="secondary-features">
      <div class="section-label">辅助功能</div>
      <div class="features-grid">
        <div class="app-card secondary-card" @click="navigateTo('/document-manager')">
          <div class="card-glow"></div>
          <div class="app-icon manager-icon">📁</div>
          <div class="card-info">
            <h3 class="card-name">文档管理中心</h3>
            <p class="card-brief">企业文档的集中存储、分类管理与版本控制</p>
          </div>
          <div class="card-button secondary-button">
            <span>管理文档</span>
            <span class="arrow">→</span>
          </div>
        </div>

        <div class="app-card secondary-card" @click="navigateTo('/programming-qa')">
          <div class="card-glow"></div>
          <div class="app-icon qa-icon">💻</div>
          <div class="card-info">
            <h3 class="card-name">编程问答助手</h3>
            <p class="card-brief">技术团队的编程知识库与问题解答</p>
          </div>
          <div class="card-button secondary-button">
            <span>咨询问题</span>
            <span class="arrow">→</span>
          </div>
        </div>

        <div class="app-card secondary-card" @click="navigateTo('/super-agent')">
          <div class="card-glow"></div>
          <div class="app-icon agent-icon">🤖</div>
          <div class="card-info">
            <h3 class="card-name">AI超级智能体</h3>
            <p class="card-brief">全能型AI助手，解决各类专业问题</p>
          </div>
          <div class="card-button secondary-button">
            <span>开始对话</span>
            <span class="arrow">→</span>
          </div>
        </div>
      </div>
    </div>

    <div class="tech-stack">
      <div class="tech-label">技术架构</div>
      <div class="tech-items">
        <span class="tech-item">Spring Boot 3.x</span>
        <span class="tech-item">Spring AI</span>
        <span class="tech-item">PostgreSQL + PGVector</span>
        <span class="tech-item">响应式架构</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useHead } from '@vueuse/head'

useHead({
  title: '企业智能文档管理平台 - AI驱动的智能文档处理',
  meta: [
    {
      name: 'description',
      content: '企业智能文档管理平台提供AI文档检索、文档总结、文档管理等核心功能，基于RAG技术和向量数据库，实现企业文档的智能化和自动化管理'
    },
    {
      name: 'keywords',
      content: '企业文档管理,AI文档助手,RAG检索,文档智能,企业知识库,智能文档处理,Spring Boot,向量数据库'
    }
  ]
})

const router = useRouter()

const navigateTo = (path) => {
  router.push(path)
}
</script>

<style scoped>
.home-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #f5f7fa 0%, #e4e8ec 100%);
  padding: 60px 20px;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', sans-serif;
}

/* 头部区域 */
.header {
  text-align: center;
  max-width: 800px;
  margin-bottom: 50px;
}

.logo-section {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 20px;
  margin-bottom: 20px;
}

.logo-icon {
  font-size: 4rem;
}

.main-title {
  font-size: 2.8rem;
  font-weight: 700;
  color: #1a1a2e;
  margin: 0;
  letter-spacing: -0.5px;
  background: linear-gradient(135deg, #1a1a2e 0%, #4a5568 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.subtitle {
  font-size: 1.25rem;
  color: #4a5568;
  margin: 16px 0;
  letter-spacing: 0.5px;
}

.title-divider {
  width: 120px;
  height: 4px;
  background: linear-gradient(90deg, #3182ce, #63b3ed);
  margin: 24px auto 0;
  border-radius: 2px;
}

/* 核心功能区域 */
.core-feature-section {
  width: 100%;
  max-width: 900px;
  margin-bottom: 50px;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.core-badge {
  background: linear-gradient(135deg, #f6e05e, #ecc94b);
  color: #744210;
  padding: 8px 20px;
  border-radius: 20px;
  font-size: 0.9rem;
  font-weight: 600;
  margin-bottom: 20px;
  box-shadow: 0 4px 12px rgba(246, 224, 94, 0.3);
}

.core-card {
  width: 100%;
  background: white;
  border-radius: 24px;
  padding: 40px;
  box-shadow: 0 20px 60px rgba(49, 130, 206, 0.15);
  border: 2px solid rgba(49, 130, 206, 0.2);
  position: relative;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

.core-glow {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, rgba(49, 130, 206, 0.05) 0%, rgba(99, 179, 237, 0.1) 100%);
  opacity: 0;
  transition: opacity 0.4s;
  pointer-events: none;
}

.core-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 30px 80px rgba(49, 130, 206, 0.25);
  border-color: rgba(49, 130, 206, 0.4);
}

.core-card:hover .core-glow {
  opacity: 1;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 24px;
}

.app-icon {
  font-size: 3.5rem;
  width: 80px;
  height: 80px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 20px;
}

.document-assistant-icon {
  background: linear-gradient(135deg, #3182ce, #63b3ed);
  box-shadow: 0 10px 30px rgba(49, 130, 206, 0.4);
}

.card-title-section {
  flex: 1;
}

.card-title {
  font-size: 1.8rem;
  font-weight: 700;
  color: #1a1a2e;
  margin: 0 0 8px 0;
}

.card-tag {
  display: inline-block;
  background: linear-gradient(135deg, #3182ce, #63b3ed);
  color: white;
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 0.85rem;
  font-weight: 500;
}

.card-description {
  font-size: 1.1rem;
  color: #4a5568;
  line-height: 1.8;
  margin-bottom: 24px;
}

.feature-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 28px;
}

.feature-tag {
  background: #ebf8ff;
  color: #2b6cb0;
  padding: 8px 16px;
  border-radius: 12px;
  font-size: 0.9rem;
  font-weight: 500;
  border: 1px solid rgba(49, 130, 206, 0.2);
}

.primary-button {
  background: linear-gradient(135deg, #3182ce, #2b6cb0);
  color: white;
  padding: 16px 32px;
  border-radius: 16px;
  font-size: 1.1rem;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  gap: 10px;
  box-shadow: 0 8px 24px rgba(49, 130, 206, 0.4);
  transition: all 0.3s;
}

.primary-button:hover {
  transform: scale(1.05);
  box-shadow: 0 12px 32px rgba(49, 130, 206, 0.5);
}

.arrow {
  transition: transform 0.3s;
}

.primary-button:hover .arrow {
  transform: translateX(4px);
}

/* 辅助功能区域 */
.secondary-features {
  width: 100%;
  max-width: 1100px;
  margin-bottom: 50px;
}

.section-label {
  font-size: 1.1rem;
  font-weight: 600;
  color: #718096;
  margin-bottom: 24px;
  text-transform: uppercase;
  letter-spacing: 2px;
  text-align: center;
}

.features-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
}

.secondary-card {
  background: white;
  border-radius: 20px;
  padding: 28px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.08);
  border: 1px solid rgba(0, 0, 0, 0.06);
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
}

.secondary-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 16px 48px rgba(0, 0, 0, 0.12);
}

.secondary-card .card-glow {
  position: absolute;
  top: 0;
  left: 0;
  width: 200%;
  height: 200%;
  background: radial-gradient(circle at center, rgba(49, 130, 206, 0.08) 0%, transparent 70%);
  opacity: 0;
  transition: opacity 0.4s;
  pointer-events: none;
}

.secondary-card:hover .card-glow {
  opacity: 1;
}

.secondary-card .app-icon {
  width: 64px;
  height: 64px;
  font-size: 2.8rem;
  margin-bottom: 16px;
}

.manager-icon {
  background: linear-gradient(135deg, #48bb78, #38a169);
  box-shadow: 0 6px 20px rgba(72, 187, 120, 0.4);
}

.qa-icon {
  background: linear-gradient(135deg, #ed8936, #dd6b20);
  box-shadow: 0 6px 20px rgba(237, 137, 54, 0.4);
}

.agent-icon {
  background: linear-gradient(135deg, #9f7aea, #805ad5);
  box-shadow: 0 6px 20px rgba(159, 122, 234, 0.4);
}

.card-info {
  flex: 1;
  margin-bottom: 20px;
}

.card-name {
  font-size: 1.3rem;
  font-weight: 600;
  color: #1a1a2e;
  margin: 0 0 10px 0;
}

.card-brief {
  font-size: 0.95rem;
  color: #718096;
  line-height: 1.6;
  margin: 0;
}

.secondary-button {
  background: #f7fafc;
  color: #4a5568;
  padding: 12px 20px;
  border-radius: 12px;
  font-size: 0.95rem;
  font-weight: 500;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  border: 1px solid #e2e8f0;
  transition: all 0.3s;
}

.secondary-button:hover {
  background: linear-gradient(135deg, #3182ce, #2b6cb0);
  color: white;
  border-color: transparent;
  transform: scale(1.02);
}

.secondary-button:hover .arrow {
  transform: translateX(3px);
}

/* 技术栈区域 */
.tech-stack {
  width: 100%;
  max-width: 800px;
  text-align: center;
  padding: 32px;
  background: white;
  border-radius: 20px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
}

.tech-label {
  font-size: 1rem;
  font-weight: 600;
  color: #a0aec0;
  margin-bottom: 20px;
  text-transform: uppercase;
  letter-spacing: 2px;
}

.tech-items {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 16px;
}

.tech-item {
  background: linear-gradient(135deg, #edf2f7, #e2e8f0);
  color: #4a5568;
  padding: 10px 20px;
  border-radius: 12px;
  font-size: 0.95rem;
  font-weight: 500;
  border: 1px solid #e2e8f0;
}

/* 响应式设计 */
@media (max-width: 1024px) {
  .features-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .main-title {
    font-size: 2rem;
  }

  .logo-section {
    flex-direction: column;
    gap: 12px;
  }

  .logo-icon {
    font-size: 3rem;
  }

  .subtitle {
    font-size: 1.1rem;
  }

  .core-card {
    padding: 28px;
  }

  .card-header {
    flex-direction: column;
    text-align: center;
  }

  .card-title {
    font-size: 1.5rem;
  }

  .features-grid {
    grid-template-columns: 1fr;
  }

  .feature-tags {
    justify-content: center;
  }

  .tech-items {
    gap: 10px;
  }

  .tech-item {
    padding: 8px 14px;
    font-size: 0.85rem;
  }
}

@media (max-width: 480px) {
  .home-container {
    padding: 40px 16px;
  }

  .header {
    margin-bottom: 36px;
  }

  .main-title {
    font-size: 1.7rem;
  }

  .subtitle {
    font-size: 1rem;
  }

  .core-badge {
    font-size: 0.8rem;
    padding: 6px 16px;
  }

  .core-card {
    padding: 24px;
  }

  .app-icon {
    width: 70px;
    height: 70px;
    font-size: 3rem;
  }

  .card-title {
    font-size: 1.3rem;
  }

  .card-description {
    font-size: 1rem;
  }

  .feature-tag {
    padding: 6px 12px;
    font-size: 0.85rem;
  }

  .primary-button {
    padding: 14px 24px;
    font-size: 1rem;
  }

  .secondary-card {
    padding: 22px;
  }

  .secondary-card .app-icon {
    width: 56px;
    height: 56px;
    font-size: 2.4rem;
  }

  .card-name {
    font-size: 1.15rem;
  }

  .card-brief {
    font-size: 0.9rem;
  }

  .tech-stack {
    padding: 24px 16px;
  }
}
</style>
