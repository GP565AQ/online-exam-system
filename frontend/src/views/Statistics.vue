<template>
  <div>
    <el-row :gutter="20">
      <el-col :span="24" v-for="item in overview" :key="item.paperId" style="margin-bottom:20px">
        <el-card shadow="never">
          <template #header><span>{{ item.paperName }} — 考试统计</span></template>
          <el-row :gutter="20">
            <el-col :span="4" v-for="s in statCards(item)" :key="s.label">
              <div class="stat-item">
                <div class="stat-value">{{ s.value }}</div>
                <div class="stat-label">{{ s.label }}</div>
              </div>
            </el-col>
          </el-row>
          <el-divider content-position="left">分数段分布</el-divider>
          <div ref="chartRefs" style="height:250px"></div>
        </el-card>
      </el-col>
    </el-row>
    <el-empty v-if="!overview.length" description="暂无统计数据（先让学生完成考试）" />
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { statsApi } from '../api'

const overview = ref([])
const chartRefs = ref([])
const statCards = item => [
  { label: '考试人数', value: item.examCount },
  { label: '平均分', value: item.avgScore },
  { label: '最高分', value: item.maxScore },
  { label: '最低分', value: item.minScore },
  { label: '及格率', value: (item.passRate * 100).toFixed(0) + '%' }
]

onMounted(async () => {
  overview.value = await statsApi.overview()
  await nextTick()
  document.querySelectorAll('.el-card > div[style*="250px"]').forEach((el, idx) => {
    if (!overview.value[idx]) return
    const chart = echarts.init(el)
    const data = overview.value[idx].distribution
    chart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: data.map(d => d.range) },
      yAxis: { type: 'value' },
      series: [{ type: 'bar', data: data.map(d => d.count), itemStyle: { color: '#409eff' } }]
    })
  })
})
</script>

<style scoped>
.stat-item { text-align: center; }
.stat-value { font-size: 24px; font-weight: bold; color: #409eff; }
.stat-label { color: #909399; margin-top: 4px; }
</style>
