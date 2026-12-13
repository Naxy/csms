<template>
  <div class="user-chat-page">
    <div class="chat-container">
      <!-- 顶栏 -->
      <div class="chat-top">
        <el-icon size="20" color="#409eff"><ChatDotRound /></el-icon>
        <span>智能客服 · 小智</span>
        <el-tag :type="statusType" size="small" style="margin-left:auto">{{ statusLabel }}</el-tag>
      </div>

      <!-- 消息区 -->
      <div class="msg-area" ref="msgArea">
        <div class="welcome-msg" v-if="messages.length === 0">
          您好！我是智能客服小智，有什么可以帮您？<br>
          您可以询问订单状态、申请退款、查询物流等。
        </div>
        <div
          v-for="(msg, i) in messages"
          :key="i"
          class="msg-row"
          :class="msg.role === 'USER' ? 'right' : 'left'"
        >
          <div class="avatar">
            <span v-if="msg.role === 'USER'">我</span>
            <span v-else-if="msg.role === 'AI'">智</span>
            <span v-else>客</span>
          </div>
          <div class="bubble" :class="msg.role.toLowerCase()">
            <span class="role-tag" v-if="msg.role !== 'USER'">
              {{ msg.role === 'AI' ? '小智' : msg.senderName || '客服' }}
            </span>
            {{ msg.content }}
          </div>
        </div>
        <div v-if="waiting" class="msg-row left">
          <div class="avatar"><span>{{ sessionStatus === 'HUMAN_SERVING' ? '客' : '智' }}</span></div>
          <div class="bubble ai typing">
            {{ sessionStatus === 'HUMAN_SERVING' ? '消息已转人工客服' : '小智正在思考' }}<span class="dot">...</span>
          </div>
        </div>
      </div>

      <!-- 输入区 -->
      <div class="input-area">
        <div class="user-setup" v-if="!connected">
          <el-input v-model="userId" placeholder="用户ID（如1001）" style="width:120px" />
          <el-input v-model="username" placeholder="用户名（如张三）" style="width:120px" />
          <el-button type="primary" @click="connect">开始对话</el-button>
        </div>
        <div class="input-row" v-else>
          <el-input
            v-model="inputText"
            placeholder="请描述您的问题..."
            @keydown.enter.prevent="sendMsg"
            :disabled="waiting"
          />
          <el-button type="primary" :disabled="waiting || !inputText.trim()" @click="sendMsg">发送</el-button>
        </div>
        <div class="quick-btns" v-if="connected">
          <el-button size="small" @click="quickSend('我的订单状态怎么样？')">查订单</el-button>
          <el-button size="small" @click="quickSend('我想申请退款')">申请退款</el-button>
          <el-button size="small" @click="quickSend('物流信息在哪里查？')">查物流</el-button>
          <el-button size="small" @click="quickSend('我要投诉')">投诉</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, nextTick } from 'vue'
import { ElMessage } from 'element-plus'

const userId = ref('1001')
const username = ref('测试用户')
const connected = ref(false)
const sessionId = ref('')
const inputText = ref('')
const messages = ref([])
const waiting = ref(false)
const msgArea = ref(null)

let ws = null
let waitTimer = null

const sessionStatus = ref('AI_SERVING')
const statusLabel = computed(() => ({
  AI_SERVING: 'AI 服务中', HUMAN_SERVING: '人工服务中', CLOSED: '已关闭'
})[sessionStatus.value] || '')
const statusType = computed(() => ({
  AI_SERVING: 'primary', HUMAN_SERVING: 'warning', CLOSED: 'info'
})[sessionStatus.value] || '')

function connect() {
  if (!userId.value || !username.value) {
    ElMessage.warning('请输入用户ID和用户名')
    return
  }
  const proto = location.protocol === 'https:' ? 'wss' : 'ws'
  ws = new WebSocket(`${proto}://${location.host}/ws/chat`)

  ws.onopen = () => {
    ws.send(JSON.stringify({
      type: 'INIT',
      userId: Number(userId.value),
      username: username.value,
      sessionId: sessionId.value || null
    }))
  }

  ws.onmessage = (e) => {
    const data = JSON.parse(e.data)
    if (data.type === 'INIT_OK') {
      sessionId.value = data.sessionId
      sessionStatus.value = data.status
      connected.value = true
      ElMessage.success('已连接到客服系统')
    } else if (data.type === 'CHAT') {
      clearWaitTimer()
      waiting.value = false
      // 同步人工/AI 状态，让顶栏标签和等待提示跟着变
      if (data.content && data.content.includes('已接入')) {
        sessionStatus.value = 'HUMAN_SERVING'
      } else if (data.content && data.content.includes('转回AI客服')) {
        sessionStatus.value = 'AI_SERVING'
      }
      messages.value.push({
        role: data.role,
        senderName: data.senderName,
        content: data.content
      })
      nextTick(scrollBottom)
    } else if (data.type === 'ERROR') {
      ElMessage.error(data.message)
    }
  }

  ws.onclose = () => {
    connected.value = false
    clearWaitTimer()
    ElMessage.warning('连接已断开')
  }

  ws.onerror = () => ElMessage.error('WebSocket 连接失败')
}

function clearWaitTimer() {
  if (waitTimer) { clearTimeout(waitTimer); waitTimer = null }
}

function sendMsg() {
  const content = inputText.value.trim()
  if (!content || waiting.value) return
  messages.value.push({ role: 'USER', senderName: username.value, content })
  inputText.value = ''
  waiting.value = true
  nextTick(scrollBottom)
  ws.send(JSON.stringify({ type: 'CHAT', content }))
  // 兜底：120 秒仍未收到回复则解除等待，避免永久卡在“正在思考”
  clearWaitTimer()
  waitTimer = setTimeout(() => {
    if (waiting.value) {
      waiting.value = false
      ElMessage.warning('暂未收到回复，可重试或稍后再发')
    }
  }, 120000)
}

function quickSend(text) {
  inputText.value = text
  sendMsg()
}

function scrollBottom() {
  if (msgArea.value) msgArea.value.scrollTop = msgArea.value.scrollHeight
}
</script>

<style scoped>
.user-chat-page {
  min-height: 100vh; background: #f0f2f5;
  display: flex; align-items: center; justify-content: center;
}
.chat-container {
  width: 460px; height: 700px; background: #fff; border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0,0,0,0.12); display: flex; flex-direction: column; overflow: hidden;
}
.chat-top {
  padding: 14px 20px; background: #fff; border-bottom: 1px solid #eee;
  display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 600;
}
.msg-area { flex: 1; overflow-y: auto; padding: 16px; background: #f8f9fa; }
.welcome-msg {
  text-align: center; color: #67c23a; font-size: 14px;
  padding: 20px; background: #f0f9eb; border-radius: 10px; margin-bottom: 10px;
}
.msg-row { display: flex; align-items: flex-start; margin-bottom: 14px; gap: 10px; }
.msg-row.right { flex-direction: row-reverse; }
.avatar {
  width: 36px; height: 36px; border-radius: 50%; background: #409eff;
  display: flex; align-items: center; justify-content: center;
  color: #fff; font-size: 13px; font-weight: bold; flex-shrink: 0;
}
.msg-row.right .avatar { background: #606266; }
.bubble {
  max-width: 72%; padding: 10px 14px; border-radius: 12px;
  font-size: 14px; word-break: break-word; line-height: 1.6;
  background: #fff; border: 1px solid #e9ecef;
}
.bubble.user { background: #409eff; color: #fff; border: none; }
.bubble.ai { background: #fff; }
.bubble.agent { background: #fdf6ec; border-color: #e6a23c; }
.bubble.system { background: #f4f4f5; color: #909399; font-size: 12px; font-style: italic; }
.role-tag { font-size: 12px; color: #999; display: block; margin-bottom: 4px; }
.typing { color: #999; font-style: italic; }
@keyframes blink { 0%,100%{opacity:1} 50%{opacity:0.3} }
.dot { animation: blink 1.2s infinite; }
.input-area {
  padding: 12px 16px; border-top: 1px solid #eee; background: #fff;
  display: flex; flex-direction: column; gap: 8px;
}
.user-setup { display: flex; gap: 8px; align-items: center; }
.input-row { display: flex; gap: 8px; }
.input-row .el-input { flex: 1; }
.quick-btns { display: flex; gap: 6px; flex-wrap: wrap; }
</style>
