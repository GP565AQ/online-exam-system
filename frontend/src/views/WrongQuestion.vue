<template>
  <div>
    <el-row :gutter="16" class="summary-row">
      <el-col :span="8"><el-card shadow="never"><el-statistic title="错题记录" :value="summary.total" /></el-card></el-col>
      <el-col :span="8"><el-card shadow="never"><el-statistic title="涉及题目" :value="summary.questionCount" /></el-card></el-col>
      <el-col :span="8"><el-card shadow="never"><el-statistic :title="isTeacher ? '涉及学生' : '我的错题'" :value="isTeacher ? summary.studentCount : summary.total" /></el-card></el-col>
    </el-row>

    <el-card shadow="never">
      <template #header>
        <div class="header-title">
          <span>{{ isTeacher ? '学生错题本' : '我的错题本' }}</span>
          <el-tag type="info" size="small">答错、部分得分及未作答均计入</el-tag>
        </div>
      </template>
      <el-form :inline="true" :model="filters" class="filters">
        <el-form-item label="学生" v-if="isTeacher">
          <el-select v-model="filters.studentId" placeholder="全部学生" clearable filterable style="width:180px">
            <el-option v-for="u in students" :key="u.id" :label="`${u.realName || u.username}（${u.username}）`" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="试卷ID"><el-input v-model="filters.paperId" placeholder="试卷ID" clearable style="width:130px" /></el-form-item>
        <el-form-item label="题目关键词"><el-input v-model="filters.keyword" placeholder="搜索题目内容" clearable style="width:220px" @keyup.enter="search" /></el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="records" border stripe v-loading="loading" row-key="id">
        <el-table-column v-if="isTeacher" label="学生" min-width="130">
          <template #default="{row}"><div>{{ row.studentName || row.username }}</div><div class="muted">{{ row.className || row.username }}</div></template>
        </el-table-column>
        <el-table-column label="题目" min-width="280">
          <template #default="{row}">
            <el-tag size="small" effect="plain">{{ typeText(row.type) }}</el-tag>
            <span class="question-content">{{ row.content }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="paperName" label="试卷" min-width="170" />
        <el-table-column label="作答" min-width="160">
          <template #default="{row}"><div class="answer-text">{{ formatAnswer(row, row.userAnswer) }}</div></template>
        </el-table-column>
        <el-table-column label="得分" width="90">
          <template #default="{row}"><span :class="row.gotScore >= row.fullScore ? 'full-score' : 'wrong-score'">{{ row.gotScore }} / {{ row.fullScore }}</span></template>
        </el-table-column>
        <el-table-column label="提交时间" width="175"><template #default="{row}">{{ row.submitTime || '-' }}</template></el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{row}"><el-button type="primary" link @click="showDetail(row)">查看解析</el-button></template>
        </el-table-column>
        <template #empty><el-empty description="暂无错题，继续保持" /></template>
      </el-table>
      <el-pagination v-model:current-page="page.current" v-model:page-size="page.size" :total="page.total"
        :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" class="pagination" @size-change="load" @current-change="load" />
    </el-card>

    <el-dialog v-model="detailVisible" title="错题详情" width="760px">
      <template v-if="detail">
        <div class="detail-meta">
          <el-tag size="small">{{ typeText(detail.type) }}</el-tag>
          <span>{{ detail.paperName }}</span>
          <span v-if="isTeacher">{{ detail.studentName || detail.username }} · </span>
          <span>第 {{ detail.attemptNo || 1 }} 次作答</span>
          <span>{{ detail.submitTime }}</span>
        </div>
        <h3 class="detail-title">{{ detail.content }}</h3>
        <div v-if="detail.options" class="options">
          <div v-for="item in parsedOptions(detail.options)" :key="item.key" class="option-line">{{ item.key }}. {{ item.text }}</div>
        </div>
        <el-descriptions :column="1" border class="detail-descriptions">
          <el-descriptions-item label="我的答案">{{ formatAnswer(detail, detail.userAnswer) }}</el-descriptions-item>
          <el-descriptions-item label="正确答案">{{ formatAnswer(detail, detail.standardAnswer) }}</el-descriptions-item>
          <el-descriptions-item label="得分"><span class="wrong-score">{{ detail.gotScore }} / {{ detail.fullScore }} 分</span></el-descriptions-item>
          <el-descriptions-item label="判分说明">{{ detail.gradeComment || (detail.gotScore <= 0 ? '答案未得分，请对照正确答案复习。' : '答案未完全正确，请对照参考答案查漏补缺。') }}</el-descriptions-item>
          <el-descriptions-item label="题目解析">{{ detail.analysis || '暂无解析' }}</el-descriptions-item>
        </el-descriptions>
      </template>
      <template #footer><el-button type="primary" @click="detailVisible = false">知道了</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi, wrongQuestionApi } from '../api'
import { useUserStore } from '../store'

const store = useUserStore()
const isTeacher = computed(() => ['ADMIN', 'TEACHER'].includes(store.role))
const loading = ref(false)
const records = ref([])
const students = ref([])
const summary = reactive({ total: 0, questionCount: 0, studentCount: 0 })
const filters = reactive({ studentId: null, paperId: '', keyword: '' })
const page = reactive({ current: 1, size: 10, total: 0 })
const detailVisible = ref(false)
const detail = ref(null)
const typeText = type => ({ SINGLE: '单选题', MULTI: '多选题', JUDGE: '判断题', SHORT: '简答题' }[type] || type)

const parsedOptions = raw => {
  if (Array.isArray(raw)) return raw
  try { return JSON.parse(raw || '[]') } catch { return [] }
}
const optionText = (row, key) => {
  const option = parsedOptions(row.options).find(item => item.key === key)
  return option ? option.text : key
}
const formatAnswer = (row, answer) => {
  if (answer === null || answer === undefined || String(answer).trim() === '') return '未作答'
  const text = String(answer).trim()
  if (row.type === 'SHORT') return text
  return text.split(/[,，\s]+/).filter(Boolean).map(key => `${key}. ${optionText(row, key)}`).join('；')
}

const loadSummary = async () => {
  try { Object.assign(summary, await wrongQuestionApi.summary(isTeacher.value ? filters.studentId : null)) }
  catch (e) { /* 请求拦截器已提示 */ }
}
const load = async () => {
  loading.value = true
  try {
    const data = await wrongQuestionApi.page({
      current: page.current, size: page.size,
      studentId: isTeacher.value ? filters.studentId : null,
      paperId: filters.paperId || null,
      keyword: filters.keyword || null
    })
    records.value = data.records
    page.total = data.total
    await loadSummary()
  } finally { loading.value = false }
}
const search = () => { page.current = 1; load() }
const reset = () => {
  Object.assign(filters, { studentId: null, paperId: '', keyword: '' })
  search()
}
const showDetail = row => { detail.value = row; detailVisible.value = true }

onMounted(async () => {
  if (isTeacher.value) {
    try { students.value = (await authApi.users()).filter(u => u.role === 'STUDENT') } catch (e) { /* 已提示 */ }
  }
  await load()
})
</script>

<style scoped>
.summary-row { margin-bottom: 16px; }
.header-title { display:flex; align-items:center; gap:12px; font-weight:600; }
.filters { margin-bottom: 8px; }
.pagination { margin-top: 18px; justify-content: flex-end; }
.question-content { margin-left: 8px; line-height: 1.6; }
.muted { color:#909399; font-size:12px; }
.answer-text { white-space:pre-wrap; line-height:1.6; }
.full-score { color:#67c23a; font-weight:600; }
.wrong-score { color:#f56c6c; font-weight:600; }
.detail-meta { display:flex; flex-wrap:wrap; align-items:center; gap:10px; color:#606266; font-size:13px; }
.detail-title { font-size:17px; line-height:1.7; margin:18px 0 12px; }
.options { background:#f5f7fa; padding:12px 16px; border-radius:4px; margin-bottom:16px; }
.option-line { line-height:1.9; }
.detail-descriptions { margin-top:16px; }
</style>
