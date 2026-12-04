<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span>正在考试
            <el-tag v-if="attemptNo" size="small" type="warning" style="margin-left:8px">第 {{ attemptNo }} 次作答 / 共 3 次</el-tag>
          </span>
          <div>
            <el-icon style="vertical-align:middle"><AlarmClock /></el-icon>
            <span style="font-size:18px;font-weight:bold;margin-left:6px" :style="{color: remaining < 300 ? '#f56c6c' : '#409eff'}">{{ timeText }}</span>
            <el-button type="danger" style="margin-left:20px" @click="submitExam">交 卷</el-button>
          </div>
        </div>
      </template>
      <div v-loading="loading">
        <div v-for="(q, i) in questions" :key="q.id" class="question-item" :ref="el => questionRefs[i] = el">
          <p class="q-title"><strong>{{ i + 1 }}. [{{ typeText(q.type) }}] {{ q.content }}</strong> <el-tag size="small">{{ q.score }}分</el-tag></p>
          <div v-if="q.type !== 'SHORT'" class="q-options">
            <el-radio-group v-if="q.type === 'SINGLE' || q.type === 'JUDGE'" v-model="answers[q.id]">
              <el-radio v-for="opt in q.options" :key="opt.key" :value="opt.key" style="display:block;margin:8px 0">
                {{ opt.key }}. {{ opt.text }}
              </el-radio>
            </el-radio-group>
            <el-checkbox-group v-else v-model="multiAnswers[q.id]">
              <el-checkbox v-for="opt in q.options" :key="opt.key" :value="opt.key" style="display:block;margin:8px 0">
                {{ opt.key }}. {{ opt.text }}
              </el-checkbox>
            </el-checkbox-group>
          </div>
          <el-input v-else v-model="answers[q.id]" type="textarea" :rows="4" placeholder="请输入答案" />
        </div>
        <el-empty v-if="!loading && !questions.length" description="暂无题目" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { paperApi, examApi } from '../api'

const route = useRoute(), router = useRouter()
const recordId = route.params.recordId
const loading = ref(false), questions = ref([]), questionRefs = ref([])
const answers = reactive({}), multiAnswers = reactive({})
const remaining = ref(3600)
const attemptNo = ref(null)
let timer = null

const typeText = t => ({ SINGLE:'单选', MULTI:'多选', JUDGE:'判断', SHORT:'简答' }[t] || t)
const timeText = computed(() => {
  const m = Math.floor(remaining.value / 60), s = remaining.value % 60
  return `${String(m).padStart(2,'0')}:${String(s).padStart(2,'0')}`
})

const loadQuestions = async () => {
  loading.value = true
  try {
    // 通过考试记录获取试卷 ID 需要从 record 中读取，这里使用记录列表匹配
    const records = await examApi.records()
    const record = records.find(r => r.id == recordId)
    if (!record) throw new Error('未找到考试记录')
    attemptNo.value = record.attemptNo || 1
    questions.value = await paperApi.questions(record.paperId)
    remaining.value = 3600 // 默认 60 分钟，实际由后端控制
  } finally { loading.value = false }
}

const saveAllAnswers = async () => {
  const list = questions.value.map(q => ({
    questionId: q.id,
    userAnswer: q.type === 'MULTI' ? (multiAnswers[q.id] || []).join(',') : (answers[q.id] || '')
  })).filter(a => a.userAnswer)
  for (const a of list) {
    try { await examApi.saveAnswer(recordId, a) } catch (e) { /* 忽略单条失败 */ }
  }
}

const submitExam = async () => {
  try {
    await ElMessageBox.confirm('确定交卷吗？交卷后将自动判卷，无法修改答案。', '提示', { type:'warning' })
  } catch { return }
  const answerList = questions.value.map(q => ({
    questionId: q.id,
    userAnswer: q.type === 'MULTI' ? (multiAnswers[q.id] || []).join(',') : (answers[q.id] || '')
  }))
  const result = await examApi.submit({ recordId: Number(recordId), answers: answerList })
  clearInterval(timer)
  ElMessage.success(`交卷成功，得分：${result.totalScore}`)
  router.push(`/result/${recordId}`)
}

onMounted(() => {
  loadQuestions()
  timer = setInterval(() => {
    remaining.value--
    if (remaining.value <= 0) {
      clearInterval(timer)
      ElMessage.warning('考试时间到，系统自动交卷')
      submitExam()
    }
    if (remaining.value % 30 === 0) saveAllAnswers()
  }, 1000)
})
onBeforeUnmount(() => clearInterval(timer))
</script>

<style scoped>
.question-item { padding: 16px; margin-bottom: 12px; border: 1px solid #e4e7ed; border-radius: 6px; }
.q-title { font-size: 15px; margin-bottom: 12px; }
.q-options { padding-left: 20px; }
</style>
