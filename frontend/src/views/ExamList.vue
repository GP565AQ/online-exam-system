<template>
  <div>
    <el-card shadow="never">
      <template #header><span>在线考试 — 可参加试卷</span></template>
      <el-table :data="papers" border stripe v-loading="loading">
        <el-table-column prop="name" label="试卷名称" min-width="200" />
        <el-table-column prop="totalScore" label="总分" width="80" />
        <el-table-column prop="duration" label="时长(分钟)" width="100" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{row}">
            <el-button type="primary" @click="startExam(row)">开始考试</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !papers.length" description="暂无可参加的考试" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { paperApi, examApi } from '../api'

const router = useRouter()
const loading = ref(false), papers = ref([])

const loadData = async () => {
  loading.value = true
  try {
    const res = await paperApi.page({})
    papers.value = res.records.filter(p => p.status === 1)
  } finally { loading.value = false }
}
const startExam = async row => {
  try {
    await ElMessageBox.confirm(
      `试卷：${row.name}\n时长：${row.duration} 分钟，总分：${row.totalScore} 分。\n注意：同一试卷不可重复开考，请谨慎开始。`,
      '确认开始考试', { confirmButtonText: '开始考试', cancelButtonText: '取消', type: 'warning' })
    const recordId = await examApi.start(row.id)
    ElMessage.success('考试开始，请抓紧时间作答')
    router.push(`/exam/${recordId}`)
  } catch (e) { /* 用户取消或重复开考错误已由拦截器提示 */ }
}
onMounted(loadData)
</script>
