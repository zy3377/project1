<template>
  <div class="document-manager-container">
    <div class="header">
      <button @click="goBack" class="back-button">← 返回</button>
      <h1 class="title">文档管理</h1>
    </div>

    <div class="content">
      <!-- 文档上传区域 -->
      <div class="upload-section">
        <h2 class="section-title">上传新文档</h2>
        <div class="upload-form">
          <div class="form-group">
            <label class="form-label">文档标题</label>
            <input 
              v-model="newDocument.title" 
              type="text" 
              class="form-input" 
              placeholder="请输入文档标题"
            />
          </div>
          
          <div class="form-group">
            <label class="form-label">文档描述</label>
            <textarea 
              v-model="newDocument.description" 
              class="form-textarea" 
              placeholder="请输入文档描述"
              rows="3"
            />
          </div>
          
          <div class="form-group">
            <label class="form-label">文档分类</label>
            <select v-model="newDocument.categoryId" class="form-select">
              <option value="">请选择分类</option>
              <option 
                v-for="category in categories" 
                :key="category.id" 
                :value="category.id"
              >
                {{ category.name }}
              </option>
            </select>
          </div>
          
          <div class="form-group">
            <label class="form-label">选择文件</label>
            <div 
              class="file-drop-zone" 
              :class="{ 'drag-over': isDragOver }"
              @dragover.prevent="handleDragOver"
              @dragleave.prevent="handleDragLeave"
              @drop.prevent="handleDrop"
              @click="triggerFileInput"
            >
              <input 
                ref="fileInput" 
                type="file" 
                class="file-input" 
                @change="handleFileSelect"
                accept=".pdf,.doc,.docx,.txt,.md"
              />
              <div class="file-drop-content">
                <div v-if="selectedFile" class="file-info">
                  <div class="file-icon">📄</div>
                  <div class="file-details">
                    <div class="file-name">{{ selectedFile.name }}</div>
                    <div class="file-size">{{ formatFileSize(selectedFile.size) }}</div>
                  </div>
                  <button @click.stop="removeFile" class="remove-file-btn">✕</button>
                </div>
                <div v-else class="file-placeholder">
                  <div class="upload-icon">☁️</div>
                  <div class="upload-text">点击或拖拽文件到此处</div>
                  <div class="upload-hint">支持 PDF、Word、TXT、Markdown 格式</div>
                </div>
              </div>
            </div>
          </div>
          
          <button 
            @click="handleUpload" 
            class="upload-button"
            :disabled="!canUpload || uploading"
          >
            {{ uploading ? '上传中...' : '上传文档' }}
          </button>
        </div>
      </div>

      <!-- 文档列表 -->
      <div class="documents-section">
        <h2 class="section-title">文档列表</h2>
        <div class="search-bar">
          <input 
            v-model="searchKeyword" 
            type="text" 
            class="search-input" 
            placeholder="搜索文档..."
            @input="handleSearch"
          />
        </div>
        
        <div v-if="loading" class="loading">
          加载中...
        </div>
        
        <div v-else-if="documents.length === 0" class="empty-state">
          暂无文档
        </div>
        
        <div v-else class="document-list">
          <div 
            v-for="document in documents" 
            :key="document.id" 
            class="document-item"
          >
            <div class="document-info">
              <div class="document-title">{{ document.title }}</div>
              <div class="document-description">{{ document.description }}</div>
              <div class="document-meta">
                <span class="document-category">分类: {{ getCategoryName(document.categoryId) }}</span>
                <span class="document-date">{{ formatDate(document.createdAt) }}</span>
              </div>
            </div>
            <div class="document-actions">
              <button 
                @click="downloadDocument(document.id)" 
                class="action-button download-button"
              >
                📥 下载
              </button>
              <button 
                @click="deleteDocument(document.id)" 
                class="action-button delete-button"
              >
                🗑️ 删除
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()

const newDocument = ref({
  title: '',
  description: '',
  categoryId: ''
})

const selectedFile = ref(null)
const isDragOver = ref(false)
const uploading = ref(false)
const documents = ref([])
const categories = ref([])
const loading = ref(false)
const searchKeyword = ref('')

const fileInput = ref(null)

const canUpload = computed(() => {
  return newDocument.value.title && 
         newDocument.value.categoryId && 
         selectedFile.value
})

const goBack = () => {
  router.push('/')
}

const handleDragOver = () => {
  isDragOver.value = true
}

const handleDragLeave = () => {
  isDragOver.value = false
}

const handleDrop = (event) => {
  isDragOver.value = false
  const files = event.dataTransfer.files
  if (files.length > 0) {
    selectedFile.value = files[0]
  }
}

const triggerFileInput = () => {
  fileInput.value.click()
}

const handleFileSelect = (event) => {
  const files = event.target.files
  if (files.length > 0) {
    selectedFile.value = files[0]
  }
}

const removeFile = () => {
  selectedFile.value = null
  fileInput.value.value = ''
}

const formatFileSize = (bytes) => {
  if (bytes === 0) return '0 Bytes'
  const k = 1024
  const sizes = ['Bytes', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return Math.round(bytes / Math.pow(k, i) * 100) / 100 + ' ' + sizes[i]
}

const handleUpload = async () => {
  if (!canUpload.value || uploading.value) return

  uploading.value = true
  
  try {
    const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8123/api'
    
    // 1. 创建文档记录
    console.log('=== 开始上传流程 ===')
    console.log('步骤1：准备创建文档记录')
    console.log('请求URL:', `${baseUrl}/doc/documents`)
    console.log('请求数据:', {
      title: newDocument.value.title,
      description: newDocument.value.description,
      categoryId: parseInt(newDocument.value.categoryId)
    })
    
    const createResponse = await fetch(`${baseUrl}/doc/documents`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({
        title: newDocument.value.title,
        description: newDocument.value.description,
        categoryId: parseInt(newDocument.value.categoryId)
      })
    })
    
    console.log('创建文档响应状态:', createResponse.status)
    console.log('创建文档响应头:', createResponse.headers)
    
    if (!createResponse.ok) {
      const errorText = await createResponse.text()
      console.error('创建文档失败:', errorText)
      throw new Error('创建文档失败')
    }
    
    const document = await createResponse.json()
    console.log('文档创建成功:', document)
    console.log('文档ID:', document.id)
    
    // 2. 上传文件
    console.log('步骤2：准备上传文件')
    console.log('上传URL:', `${baseUrl}/doc/documents/${document.id}/versions`)
    console.log('文件信息:', {
      name: selectedFile.value.name,
      size: selectedFile.value.size,
      type: selectedFile.value.type
    })
    
    const formData = new FormData()
    formData.append('file', selectedFile.value)
    
    console.log('FormData 内容:')
    for (let [key, value] of formData.entries()) {
      console.log(`  ${key}:`, value)
    }
    
    const uploadResponse = await fetch(`${baseUrl}/doc/documents/${document.id}/versions`, {
      method: 'POST',
      body: formData
    })
    
    console.log('上传文件响应状态:', uploadResponse.status)
    console.log('上传文件响应头:', uploadResponse.headers)
    
    if (!uploadResponse.ok) {
      const errorText = await uploadResponse.text()
      console.error('上传文件失败:', errorText)
      throw new Error('上传文件失败')
    }
    
    const version = await uploadResponse.json()
    console.log('文件上传成功:', version)
    console.log('版本ID:', version.id)
    
    // 3. 刷新文档列表
    console.log('步骤3：刷新文档列表')
    await loadDocuments()
    
    // 4. 重置表单
    console.log('步骤4：重置表单')
    newDocument.value = {
      title: '',
      description: '',
      categoryId: ''
    }
    selectedFile.value = null
    
    alert('文档上传成功！')
  } catch (error) {
    console.error('上传失败:', error)
    console.error('错误堆栈:', error.stack)
    alert(`上传失败: ${error.message}`)
  } finally {
    uploading.value = false
  }
}

const loadDocuments = async () => {
  loading.value = true
  try {
    const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8123/api'
    const url = searchKeyword.value 
      ? `${baseUrl}/doc/documents/search?keyword=${encodeURIComponent(searchKeyword.value)}`
      : `${baseUrl}/doc/documents`
    
    const response = await fetch(url)
    const data = await response.json()
    documents.value = Array.isArray(data) ? data : []
  } catch (error) {
    console.error('加载文档失败:', error)
    documents.value = []
  } finally {
    loading.value = false
  }
}

const loadCategories = async () => {
  try {
    const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8123/api'
    const response = await fetch(`${baseUrl}/doc/categories`)
    const data = await response.json()
    categories.value = Array.isArray(data) ? data : []
  } catch (error) {
    console.error('加载分类失败:', error)
    categories.value = []
  }
}

const handleSearch = () => {
  loadDocuments()
}

const getCategoryName = (categoryId) => {
  const category = categories.value.find(c => c.id === categoryId)
  return category ? category.name : '未分类'
}

const formatDate = (dateString) => {
  const date = new Date(dateString)
  return date.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const uploadDocument = async () => {
  if (!selectedFile.value || !newDocument.value.title) {
    alert('请填写文档标题并选择文件')
    return
  }

  uploading.value = true
  try {
    const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8123/api'

    // 1. 创建文档元数据
    console.log('步骤 1：创建文档元数据')
    const createResponse = await fetch(`${baseUrl}/doc/documents`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({
        title: newDocument.value.title,
        description: newDocument.value.description,
        categoryId: parseInt(newDocument.value.categoryId)
      })
    })

    console.log('创建文档响应状态:', createResponse.status)
    console.log('创建文档响应头:', createResponse.headers)

    if (!createResponse.ok) {
      const errorText = await createResponse.text()
      console.error('创建文档失败:', errorText)
      throw new Error('创建文档失败')
    }

    const docData = await createResponse.json()
    console.log('文档创建成功:', docData)
    console.log('文档 ID:', docData.id)

    // 2. 上传文件
    console.log('步骤 2：准备上传文件')
    console.log('上传 URL:', `${baseUrl}/doc/documents/${docData.id}/versions`)
    console.log('文件信息:', {
      name: selectedFile.value.name,
      size: selectedFile.value.size,
      type: selectedFile.value.type
    })

    const formData = new FormData()
    formData.append('file', selectedFile.value)

    console.log('FormData 内容:')
    for (let [key, value] of formData.entries()) {
      console.log(`  ${key}:`, value)
    }

    const uploadResponse = await fetch(`${baseUrl}/doc/documents/${docData.id}/versions`, {
      method: 'POST',
      body: formData
    })

    console.log('上传文件响应状态:', uploadResponse.status)
    console.log('上传文件响应头:', uploadResponse.headers)

    if (!uploadResponse.ok) {
      const errorText = await uploadResponse.text()
      console.error('上传文件失败:', errorText)
      throw new Error('上传文件失败')
    }

    const version = await uploadResponse.json()
    console.log('文件上传成功:', version)
    console.log('版本 ID:', version.id)

    // 3. 刷新文档列表
    console.log('步骤 3：刷新文档列表')
    await loadDocuments()

    // 4. 重置表单
    console.log('步骤 4：重置表单')
    newDocument.value = {
      title: '',
      description: '',
      categoryId: ''
    }
    selectedFile.value = null

    alert('文档上传成功！')
  } catch (error) {
    console.error('上传失败:', error)
    console.error('错误堆栈:', error.stack)
    alert(`上传失败：${error.message}`)
  } finally {
    uploading.value = false
  }
}

const downloadDocument = async (documentId) => {
  try {
    const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8123/api'
    
    // 获取最新版本
    const docResponse = await fetch(`${baseUrl}/doc/documents/${documentId}`)
    const docData = await docResponse.json()
    
    if (!docData.latestVersion) {
      alert('该文档暂无版本')
      return
    }
    
    // 下载文件
    const downloadResponse = await fetch(
      `${baseUrl}/doc/documents/${documentId}/versions/${docData.latestVersion}/download`
    )
    
    if (!downloadResponse.ok) {
      throw new Error('下载失败')
    }
    
    // 从响应头中获取原始文件名
    const contentDisposition = downloadResponse.headers.get('Content-Disposition')
    let filename = docData.title
    if (contentDisposition) {
      const filenameMatch = contentDisposition.match(/filename="([^"]+)"/)
      if (filenameMatch && filenameMatch[1]) {
        filename = filenameMatch[1]
      }
    }
    
    const blob = await downloadResponse.blob()
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = filename
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    window.URL.revokeObjectURL(url)
  } catch (error) {
    console.error('下载失败:', error)
    alert(`下载失败：${error.message}`)
  }
}

const deleteDocument = async (documentId) => {
  if (!confirm('确定要删除这个文档吗？')) return
  
  try {
    const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8123/api'
    const response = await fetch(`${baseUrl}/doc/documents/${documentId}`, {
      method: 'DELETE'
    })
    
    if (!response.ok) {
      throw new Error('删除失败')
    }
    
    await loadDocuments()
    alert('文档删除成功')
  } catch (error) {
    console.error('删除失败:', error)
    alert(`删除失败: ${error.message}`)
  }
}

onMounted(async () => {
  await loadCategories()
  await loadDocuments()
})
</script>

<style scoped>
.document-manager-container {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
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

.content {
  flex: 1;
  padding: 24px;
  overflow-y: auto;
}

.section-title {
  font-size: 18px;
  font-weight: 600;
  color: #333;
  margin-bottom: 16px;
}

.upload-section {
  background: white;
  border-radius: 12px;
  padding: 24px;
  margin-bottom: 24px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.form-group {
  margin-bottom: 20px;
}

.form-label {
  display: block;
  font-size: 14px;
  font-weight: 500;
  color: #333;
  margin-bottom: 8px;
}

.form-input,
.form-textarea,
.form-select {
  width: 100%;
  padding: 12px 16px;
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  font-size: 14px;
  transition: all 0.3s;
  box-sizing: border-box;
}

.form-input:focus,
.form-textarea:focus,
.form-select:focus {
  outline: none;
  border-color: #667eea;
}

.form-textarea {
  resize: vertical;
  min-height: 80px;
}

.file-drop-zone {
  border: 2px dashed #e0e0e0;
  border-radius: 8px;
  padding: 32px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s;
  background: #f8f9fa;
}

.file-drop-zone:hover,
.file-drop-zone.drag-over {
  border-color: #667eea;
  background: rgba(102, 126, 234, 0.05);
}

.file-input {
  display: none;
}

.file-drop-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 120px;
}

.file-info {
  display: flex;
  align-items: center;
  gap: 16px;
  width: 100%;
  max-width: 400px;
}

.file-icon {
  font-size: 48px;
}

.file-details {
  flex: 1;
  text-align: left;
}

.file-name {
  font-size: 14px;
  font-weight: 500;
  color: #333;
  margin-bottom: 4px;
  word-break: break-all;
}

.file-size {
  font-size: 12px;
  color: #999;
}

.remove-file-btn {
  background: #ff4757;
  color: white;
  border: none;
  border-radius: 50%;
  width: 32px;
  height: 32px;
  cursor: pointer;
  font-size: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s;
}

.remove-file-btn:hover {
  background: #ff6b81;
  transform: scale(1.1);
}

.file-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.upload-icon {
  font-size: 48px;
}

.upload-text {
  font-size: 16px;
  font-weight: 500;
  color: #333;
}

.upload-hint {
  font-size: 12px;
  color: #999;
}

.upload-button {
  width: 100%;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  padding: 14px 24px;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.upload-button:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.upload-button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.documents-section {
  background: white;
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.search-bar {
  margin-bottom: 20px;
}

.search-input {
  width: 100%;
  padding: 12px 16px;
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  font-size: 14px;
  transition: all 0.3s;
  box-sizing: border-box;
}

.search-input:focus {
  outline: none;
  border-color: #667eea;
}

.loading,
.empty-state {
  text-align: center;
  padding: 40px;
  color: #999;
  font-size: 14px;
}

.document-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.document-item {
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  padding: 16px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  transition: all 0.3s;
}

.document-item:hover {
  border-color: #667eea;
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.1);
}

.document-info {
  flex: 1;
  min-width: 0;
}

.document-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin-bottom: 4px;
}

.document-description {
  font-size: 14px;
  color: #666;
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.document-meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: #999;
}

.document-actions {
  display: flex;
  gap: 8px;
  margin-left: 16px;
}

.action-button {
  padding: 8px 16px;
  border-radius: 6px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
  border: none;
}

.download-button {
  background: #4CAF50;
  color: white;
}

.download-button:hover {
  background: #45a049;
}

.delete-button {
  background: #ff4757;
  color: white;
}

.delete-button:hover {
  background: #ff6b81;
}

@media (max-width: 768px) {
  .document-item {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .document-actions {
    margin-left: 0;
    margin-top: 12px;
    width: 100%;
  }
  
  .action-button {
    flex: 1;
  }
}
</style>