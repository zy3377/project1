<template>
  <div class="document-assistant-container">
    <div class="header">
      <button @click="goBack" class="back-button">← 返回</button>
      <h1 class="title">企业智能文档助手</h1>
      <div class="chat-id">会话ID: {{ chatId || '未连接' }}</div>
    </div>

    <ChatRoom
      :messages="messages"
      :connection-status="connectionStatus"
      :ai-processing-status="aiProcessingStatus"
      ai-type="document"
      @send-message="handleSendMessage"
    />

    <div class="quick-actions">
      <div class="quick-action-title">快速操作</div>
      <div class="quick-action-buttons">
        <button 
          v-for="action in quickActions" 
          :key="action.text"
          @click="handleQuickAction(action.text)"
          class="quick-action-button"
          :disabled="connectionStatus === 'connecting'"
        >
          {{ action.text }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import ChatRoom from '../components/ChatRoom.vue'
import AiAvatarFallback from '../components/AiAvatarFallback.vue'

const router = useRouter()

const messages = ref([])
const connectionStatus = ref('disconnected')
const chatId = ref(null)
const eventSource = ref(null)
const aiProcessingStatus = ref('')

const quickActions = [
  { text: '查找部署相关文档' },
  { text: '搜索Spring Boot文档' },
  { text: '总结最新文档' },
  { text: '查询配置说明' }
]

const goBack = () => {
  router.push('/')
}

const handleSendMessage = async (message) => {
  if (!message.trim()) return


  const userMessage = {
    content: message,
    isUser: true,
    type: 'user-question',
    time: Date.now()
  }
  messages.value.push(userMessage)

  connectionStatus.value = 'connecting'
  aiProcessingStatus.value = '正在思考中...'

  try {
    await connectToAgent(message)
  } catch (error) {
    console.error('发送消息失败:', error)
    const errorMessage = {
      content: `发送消息失败: ${error.message}`,
      isUser: false,
      type: 'ai-error',
      time: Date.now()
    }
    messages.value.push(errorMessage)
    connectionStatus.value = 'disconnected'
    aiProcessingStatus.value = ''
  }
}

const handleQuickAction = (actionText) => {
  handleSendMessage(actionText)
}

const connectToAgent = async (message) => {
  const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8123/api'
  const url = `${baseUrl}/ai/doc/agent/chat?message=${encodeURIComponent(message)}${chatId.value ? `&chatId=${chatId.value}` : ''}`

  return new Promise((resolve, reject) => {
    eventSource.value = new EventSource(url)

    eventSource.value.onopen = () => {
      console.log('SSE连接已建立')
      connectionStatus.value = 'connected'
    }

    eventSource.value.onmessage = (event) => {
      const data = event.data
      console.log('收到消息:', data)

      if (data.includes('Terminated') || data.includes('执行结束')) {
        connectionStatus.value = 'disconnected'
        aiProcessingStatus.value = ''
        eventSource.value.close()
        resolve()
      } else if (data.includes('错误')) {
        const errorMessage = {
          content: data,
          isUser: false,
          type: 'ai-error',
          time: Date.now()
        }
        messages.value.push(errorMessage)
        connectionStatus.value = 'disconnected'
        aiProcessingStatus.value = ''
        eventSource.value.close()
        reject(new Error(data))
      } else if (data.includes('最终回答')) {
        aiProcessingStatus.value = '正在总结文档...'
        const aiMessage = {
          content: data.replace('最终回答：', ''),
          isUser: false,
          type: 'ai-answer',
          time: Date.now()
        }
        messages.value.push(aiMessage)
      } else if (data.includes('调用') || data.includes('工具') || data.includes('搜索') || data.includes('查找')) {
        aiProcessingStatus.value = '正在调用工具...'
        const aiMessage = {
          content: data,
          isUser: false,
          type: 'ai-answer',
          time: Date.now()
        }
        messages.value.push(aiMessage)
      } else if (data.includes('思考') || data.includes('分析') || data.includes('理解')) {
        aiProcessingStatus.value = '正在思考中...'
        const aiMessage = {
          content: data,
          isUser: false,
          type: 'ai-answer',
          time: Date.now()
        }
        messages.value.push(aiMessage)
      } else {
        aiProcessingStatus.value = '正在生成回答...'
        const aiMessage = {
          content: data,
          isUser: false,
          type: 'ai-answer',
          time: Date.now()
        }
        messages.value.push(aiMessage)
      }
    }

    eventSource.value.onerror = (error) => {
      console.error('SSE连接错误:', error)
      connectionStatus.value = 'disconnected'
      aiProcessingStatus.value = ''
      eventSource.value.close()
      reject(error)
    }

    eventSource.value.onclose = () => {
      console.log('SSE连接已关闭')
      connectionStatus.value = 'disconnected'
      aiProcessingStatus.value = ''

      resolve()
    }
  })
}

const createNewChatSession = async () => {
  try {
    const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8123/api'
    const response = await fetch(`${baseUrl}/ai/doc/agent/chat/new`, {
      method: 'POST'
    })
    const newChatId = await response.text()
    chatId.value = newChatId
    console.log('创建新会话:', newChatId)
    return newChatId
  } catch (error) {
    console.error('创建会话失败:', error)
    throw error
  }
}

const endChatSession = async () => {
  if (!chatId.value) return

  try {
    const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8123/api'
    await fetch(`${baseUrl}/ai/doc/agent/chat/${chatId.value}`, {
      method: 'DELETE'
    })
    console.log('结束会话:', chatId.value)
    chatId.value = null
  } catch (error) {
    console.error('结束会话失败:', error)
  }
}

onMounted(async () => {
  await createNewChatSession()
})

onUnmounted(() => {
  if (eventSource.value) {
    eventSource.value.close()
  }
  endChatSession()
})
</script>

<style scoped>
.document-assistant-container {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.header {
  background: rgba(255, 255, 255, 0.95);
  padding: 16px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.back-button {
  background: none;
  border: none;
  color: #667eea;
  font-size: 16px;
  cursor: pointer;
  padding: 8px 16px;
  border-radius: 20px;
  transition: all 0.3s;
}

.back-button:hover {
  background: rgba(102, 126, 234, 0.1);
}

.title {
  font-size: 20px;
  font-weight: bold;
  color: #333;
  margin: 0;
}

.chat-id {
  font-size: 12px;
  color: #999;
}

.quick-actions {
  background: white;
  padding: 16px 24px;
  border-top: 1px solid #e0e0e0;
}

.quick-action-title {
  font-size: 14px;
  color: #666;
  margin-bottom: 12px;
  font-weight: 500;
}

.quick-action-buttons {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.quick-action-button {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  padding: 10px 20px;
  border-radius: 20px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
  white-space: nowrap;
}

.quick-action-button:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.quick-action-button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

@media (max-width: 768px) {
  .header {
    padding: 12px 16px;
  }
  
  .back-button {
    font-size: 14px;
    padding: 6px 12px;
  }
  
  .title {
    font-size: 18px;
  }
  
  .chat-id {
    display: none;
  }
  
  .quick-actions {
    padding: 12px 16px;
  }
  
  .quick-action-buttons {
    gap: 8px;
  }
  
  .quick-action-button {
    padding: 8px 16px;
    font-size: 13px;
  }
}

@media (max-width: 480px) {
  .header {
    padding: 10px 12px;
  }
  
  .back-button {
    font-size: 12px;
    padding: 4px 10px;
  }
  
  .title {
    font-size: 16px;
  }
  
  .quick-action-buttons {
    gap: 6px;
  }
  
  .quick-action-button {
    padding: 6px 12px;
    font-size: 12px;
  }
}
</style>