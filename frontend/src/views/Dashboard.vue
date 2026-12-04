<template>
  <div>
    <el-row :gutter="20">
      <el-col :span="24">
        <el-card shadow="never">
          <template #header><span>欢迎，{{ store.realName || store.username }}</span></template>
          <p style="color:#606266;line-height:2">
            欢迎使用在线考试系统。本系统支持智能刷题、在线考试、AI 自动判卷、成绩查询与数据统计等功能。<br>
            当前角色：<el-tag size="small">{{ roleText }}</el-tag>
          </p>
        </el-card>
      </el-col>
    </el-row>
    <el-row :gutter="20" style="margin-top:20px">
      <el-col :span="6" v-for="stat in stats" :key="stat.label">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-value">{{ stat.value }}</div>
          <div class="stat-label">{{ stat.label }}</div>
        </el-card>
      </el-col>
    </el-row>
    <el-row :gutter="20" style="margin-top:20px">
      <el-col :span="24">
        <el-card shadow="never">
          <template #header><span>快速开始</span></template>
          <el-space wrap>
            <el-button type="primary" @click="$router.push('/exams')">参加考试</el-button>
            <el-button @click="$router.push('/scores')">成绩查询</el-button>
            <el-button v-if="isTeacher" @click="$router.push('/questions')">管理题库</el-button>
            <el-button v-if="isTeacher" @click="$router.push('/papers')">组卷管理</el-button>
          </el-space>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUserStore } from '../store'
import { examApi, questionApi, statsApi } from '../api'

const store = useUserStore()
const isTeacher = computed(() => ['ADMIN', 'TEACHER'].includes(store.role))
const roleText = computed(() => ({ ADMIN: '管理员', TEACHER: '教师', STUDENT: '学生' }[store.role] || '用户'))
const stats = ref([
  { label: '我的考试', value: '-' },
  { label: '题库题目', value: '-' },
  { label: '试卷数量', value: '-' },
  { label: '系统状态', value: '正常' }
])

onMounted(async () => {
  try {
    const records = await examApi.records()
    stats.value[0].value = records.length
  } catch (e) { /* ignore */ }
})
</script>

<style scoped>
.stat-card { text-align: center; }
.stat-value { font-size: 32px; font-weight: bold; color: #409eff; }
.stat-label { color: #909399; margin-top: 8px; }
</style>
