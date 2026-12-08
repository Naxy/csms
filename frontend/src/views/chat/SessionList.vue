<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div style="display:flex;align-items:center;justify-content:space-between">
          <span>会话列表</span>
          <el-radio-group v-model="filterStatus" @change="loadData" size="small">
            <el-radio-button label="">全部</el-radio-button>
            <el-radio-button label="AI_SERVING">AI服务中</el-radio-button>
            <el-radio-button label="HUMAN_SERVING">人工服务中</el-radio-button>
            <el-radio-button label="CLOSED">已关闭</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <el-table :data="sessions" v-loading="loading" stripe border>
        <el-table-column prop="id" label="会话ID" width="280" />
        <el-table-column prop="username" label="用户" width="100" />
        <el-table-column prop="status" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="agentName" label="接管客服" width="120">
          <template #default="{ row }">{{ row.agentName || '-' }}</template>
        </el-table-column>
        <el-table-column prop="lastMessage" label="最后消息" show-overflow-tooltip />
        <el-table-column prop="lastMessageAt" label="最后消息时间" width="160" />
        <el-table-column prop="unreadCount" label="未读" width="70">
          <template #default="{ row }">
            <el-badge :value="row.unreadCount" :hidden="!row.unreadCount" type="danger">
              <span>{{ row.unreadCount }}</span>
            </el-badge>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="viewHistory(row)">历史记录</el-button>
            <el-button
              v-if="row.status !== 'CLOSED'"
              size="small" type="warning"
              @click="goToAgentChat(row)">接管/回复</el-button>
            <el-button
              v-if="row.status !== 'CLOSED'"
              size="small" type="danger"
              @click="closeSession(row)">关闭</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        layout="total, prev, pager, next"
        style="margin-top:16px"
        @change="loadData"
      />
    </el-card>

    <!-- 聊天历史对话框 -->
    <el-dialog v-model="showHistory" title="聊天历史记录" width="600px">
      <div class="history-box">
        <div
          v-for="msg in messages"
          :key="msg.id"
          class="msg-item"
          :class="msg.role.toLowerCase()"
        >
          <div class="msg-meta">
            <span class="sender">{{ msg.senderName || msg.role }}</span>
            <span class="time">{{ msg.createdAt }}</span>
          </div>
          <div class="msg-bubble" :class="msg.role.toLowerCase()">{{ msg.content }}</div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { chatApi } from '@/api/chat'

const router = useRouter()
const loading = ref(false)
const sessions = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const filterStatus = ref('')
const showHistory = ref(false)
const messages = ref([])

const statusLabel = (s) => ({ AI_SERVING: 'AI服务中', HUMAN_SERVING: '人工服务中', CLOSED: '已关闭' })[s] || s
const statusType = (s) => ({ AI_SERVING: 'primary', HUMAN_SERVING: 'warning', CLOSED: 'info' })[s] || ''

async function loadData() {
  loading.value = true
  try {
    const res = await chatApi.listSessions({ page: page.value, size: size.value, status: filterStatus.value })
    sessions.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

async function viewHistory(row) {
  const res = await chatApi.getMessages(row.id)
  messages.value = res.data
  showHistory.value = true
  chatApi.markRead(row.id)
}

function goToAgentChat(row) {
  router.push(`/chat/agent/${row.id}`)
}

async function closeSession(row) {
  await chatApi.closeSession(row.id)
  ElMessage.success('会话已关闭')
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.history-box { max-height: 500px; overflow-y: auto; padding: 10px; }
.msg-item { margin-bottom: 14px; }
.msg-meta { font-size: 12px; color: #999; margin-bottom: 4px; }
.msg-meta .sender { font-weight: 600; margin-right: 8px; }
.msg-bubble {
  display: inline-block;
  padding: 8px 14px;
  border-radius: 12px;
  max-width: 80%;
  word-break: break-word;
  background: #f0f0f0;
  color: #333;
}
.msg-bubble.user { background: #409eff; color: #fff; }
.msg-bubble.ai { background: #67c23a; color: #fff; }
.msg-bubble.agent { background: #e6a23c; color: #fff; }
.msg-bubble.system { background: #c8c9cc; color: #666; font-size: 12px; }
</style>
