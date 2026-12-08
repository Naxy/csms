<template>
  <div class="agent-chat-wrap">
    <el-card shadow="never" class="chat-card">
      <template #header>
        <div class="chat-header">
          <div class="user-info">
            <el-icon><User /></el-icon>
            <span>会话：{{ sessionId }}</span>
            <el-tag :type="statusType(session.status)" size="small" style="margin-left:8px">
              {{ statusLabel(session.status) }}
            </el-tag>
          </div>
          <div class="actions">
            <el-button
              v-if="session.status === 'AI_SERVING'"
              type="warning" size="small"
              @click="takeOver">接管会话</el-button>
            <el-button
              v-if="session.status === 'HUMAN_SERVING'"
              type="primary" size="small"
              @click="releaseToAI">释放给AI</el-button>
            <el-button size="small" @click="$router.back()">返回</el-button>
          </div>
        </div>
      </template>

      <!-- 消息列表 -->
      <div class="msg-list" ref="msgList">
        <div
          v-for="msg in messages"
          :key="msg.id"
          class="msg-item"
          :class="'msg-' + msg.role.toLowerCase()"
        >
          <div class="msg-meta">
            <span class="sender">{{ msg.senderName || msg.role }}</span>
            <span class="time">{{ msg.createdAt }}</span>
          </div>
          <div class="bubble" :class="msg.role.toLowerCase()">{{ msg.content }}</div>
        </div>

        <!-- 实时 WS 消息 -->
        <div
          v-for="(msg, i) in wsMessages"
          :key="'ws-'+i"
          class="msg-item"
          :class="'msg-' + msg.role.toLowerCase()"
        >
          <div class="msg-meta">
            <span class="sender">{{ msg.senderName }}</span>
          </div>
          <div class="bubble" :class="msg.role.toLowerCase()">{{ msg.content }}</div>
        </div>
      </div>

      <!-- 输入框 -->
      <div class="input-area">
        <el-input
          v-model="inputText"
          type="textarea"
          :rows="2"
          placeholder="输入回复内容（人工接管后可发送）..."
          :disabled="session.status !== 'HUMAN_SERVING'"
          @keydown.ctrl.enter="sendMsg"
        />
        <el-button
          type="primary"
          :disabled="session.status !== 'HUMAN_SERVING' || !inputText.trim()"
          @click="sendMsg"
          style="margin-top:8px"
        >发送 (Ctrl+Enter)</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { chatApi } from '@/api/chat'

const route = useRoute()
const sessionId = route.params.sessionId

// 模拟客服信息（实际项目应从登录态获取）
const AGENT_ID = 9001
const AGENT_NAME = '客服小张'

const session = ref({ status: '' })
const messages = ref([])
const wsMessages = ref([])
const inputText = ref('')
const msgList = ref(null)

let ws = null

const statusLabel = (s) => ({ AI_SERVING: 'AI服务中', HUMAN_SERVING: '人工服务中', CLOSED: '已关闭' })[s] || s
const statusType = (s) => ({ AI_SERVING: 'primary', HUMAN_SERVING: 'warning', CLOSED: 'info' })[s] || ''

async function loadHistory() {
  const [sessionRes, msgRes] = await Promise.all([
    chatApi.getSession(sessionId),
    chatApi.getMessages(sessionId)
  ])
  session.value = sessionRes.data
  messages.value = msgRes.data
  chatApi.markRead(sessionId)
  scrollBottom()
}

function connectWs() {
  const proto = location.protocol === 'https:' ? 'wss' : 'ws'
  ws = new WebSocket(`${proto}://${location.host}/ws/chat`)
  ws.onopen = () => {
    // 以客服身份连接（通过 TAKE_OVER 绑定会话）
    if (session.value.status === 'HUMAN_SERVING' && session.value.agentId === AGENT_ID) {
      ws.send(JSON.stringify({
        type: 'TAKE_OVER',
        sessionId,
        agentId: AGENT_ID,
        agentName: AGENT_NAME
      }))
    }
  }
  ws.onmessage = (e) => {
    const data = JSON.parse(e.data)
    if (data.type === 'CHAT') {
      wsMessages.value.push(data)
      nextTick(scrollBottom)
    } else if (data.type === 'TAKE_OVER_OK') {
      session.value.status = 'HUMAN_SERVING'
      ElMessage.success('已成功接管会话')
    }
  }
}

async function takeOver() {
  if (!ws || ws.readyState !== WebSocket.OPEN) connectWs()
  setTimeout(() => {
    ws.send(JSON.stringify({
      type: 'TAKE_OVER',
      sessionId,
      agentId: AGENT_ID,
      agentName: AGENT_NAME
    }))
  }, 300)
}

async function releaseToAI() {
  await chatApi.releaseToAI(sessionId)
  if (ws && ws.readyState === WebSocket.OPEN) {
    ws.send(JSON.stringify({ type: 'RELEASE', sessionId }))
  }
  session.value.status = 'AI_SERVING'
  wsMessages.value.push({ role: 'SYSTEM', senderName: '系统', content: '会话已转回AI客服' })
  ElMessage.success('已释放给AI')
}

function sendMsg() {
  if (!inputText.value.trim()) return
  if (ws && ws.readyState === WebSocket.OPEN) {
    ws.send(JSON.stringify({
      type: 'AGENT_CHAT',
      agentId: AGENT_ID,
      agentName: AGENT_NAME,
      content: inputText.value.trim()
    }))
    wsMessages.value.push({ role: 'AGENT', senderName: AGENT_NAME, content: inputText.value.trim() })
    inputText.value = ''
    nextTick(scrollBottom)
  }
}

function scrollBottom() {
  if (msgList.value) msgList.value.scrollTop = msgList.value.scrollHeight
}

onMounted(() => {
  loadHistory()
  connectWs()
})

onUnmounted(() => {
  if (ws) ws.close()
})
</script>

<style scoped>
.agent-chat-wrap { height: calc(100vh - 100px); display: flex; }
.chat-card { flex: 1; display: flex; flex-direction: column; overflow: hidden; }
.chat-card :deep(.el-card__body) { flex: 1; display: flex; flex-direction: column; padding: 0; overflow: hidden; }
.chat-header { display: flex; justify-content: space-between; align-items: center; }
.user-info { display: flex; align-items: center; gap: 8px; font-size: 14px; font-weight: 600; }
.msg-list { flex: 1; overflow-y: auto; padding: 16px; background: #f8f9fa; }
.msg-item { margin-bottom: 14px; }
.msg-meta { font-size: 12px; color: #999; margin-bottom: 4px; }
.sender { font-weight: 600; margin-right: 8px; }
.bubble {
  display: inline-block; padding: 8px 14px; border-radius: 12px;
  max-width: 75%; word-break: break-word; background: #e9ecef;
}
.bubble.user { background: #409eff; color: #fff; }
.bubble.ai { background: #67c23a; color: #fff; }
.bubble.agent { background: #e6a23c; color: #fff; }
.bubble.system { background: #c8c9cc; color: #666; font-size: 12px; font-style: italic; }
.input-area { padding: 12px 16px; border-top: 1px solid #eee; background: #fff; }
</style>
