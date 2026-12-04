<template>
  <div>
    <el-card shadow="never">
      <template #header><span>我的成绩</span></template>
      <el-table :data="records" border stripe v-loading="loading">
        <el-table-column prop="id" label="记录ID" width="90" />
        <el-table-column prop="paperId" label="试卷ID" width="90" />
        <el-table-column label="第几次" width="90">
          <template #default="{row}">{{ row.attemptNo || 1 }} / 3</template>
        </el-table-column>
        <el-table-column prop="startTime" label="开始时间" width="180" />
        <el-table-column prop="submitTime" label="提交时间" width="180" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{row}"><el-tag size="small" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="totalScore" label="得分" width="90" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{row}">
            <el-button type="primary" link @click="$router.push(`/result/${row.id}`)" v-if="row.status === 'GRADED'">查看详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !records.length" description="暂无考试记录" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { examApi } from '../api'
const loading = ref(false), records = ref([])
const statusType = s => ({ GRADED:'success', SUBMITTED:'', IN_PROGRESS:'warning', OVERDUE:'danger' }[s])
const statusText = s => ({ GRADED:'已判卷', SUBMITTED:'已交卷', IN_PROGRESS:'进行中', OVERDUE:'已超时' }[s])
onMounted(async () => { loading.value = true; try { records.value = await examApi.records() } finally { loading.value = false } })
</script>
