<template>
  <div>
    <el-card shadow="never" v-if="result">
      <template #header><span>考试成绩 — {{ result.paperName }}</span></template>
      <el-row :gutter="20" style="margin-bottom:20px">
        <el-col :span="6" v-for="s in scoreCards" :key="s.label">
          <el-card shadow="hover" class="score-card">
            <div class="score-value" :style="{color:s.color}">{{ s.value }}</div>
            <div class="score-label">{{ s.label }}</div>
          </el-card>
        </el-col>
      </el-row>
      <el-divider content-position="left">答题详情</el-divider>
      <div v-for="(d,i) in result.details" :key="d.questionId" class="detail-item">
        <p><strong>{{ i+1 }}. {{ d.content }}</strong></p>
        <p>你的答案：<span :style="{color: d.correct ? '#67c23a' : '#f56c6c'}">{{ d.userAnswer || '（未作答）' }}</span>
          　正确答案：<span style="color:#67c23a">{{ d.correctAnswer }}</span>
          　得分：<el-tag size="small" :type="d.correct ? 'success' : 'danger'">{{ d.gotScore }}/{{ d.fullScore }}</el-tag></p>
        <p v-if="d.comment" style="color:#909399;font-size:13px">AI 判分：{{ d.comment }}</p>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { examApi } from '../api'

const route = useRoute()
const result = ref(null)
const scoreCards = computed(() => result.value ? [
  { label: '总分', value: `${result.value.totalScore}/${result.value.fullScore}`, color: '#409eff' },
  { label: '客观题', value: result.value.objectiveScore, color: '#67c23a' },
  { label: '主观题', value: result.value.subjectiveScore, color: '#e6a23c' },
  { label: '错题数', value: result.value.wrongCount, color: '#f56c6c' }
] : [])
onMounted(async () => { result.value = await examApi.result(route.params.recordId) })
</script>

<style scoped>
.score-card { text-align: center; }
.score-value { font-size: 28px; font-weight: bold; }
.score-label { color: #909399; margin-top: 6px; }
.detail-item { padding: 12px; border-bottom: 1px solid #ebeef5; }
</style>
