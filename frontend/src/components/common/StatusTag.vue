<template>
  <span
    class="status-tag"
    :style="{ backgroundColor: colors.bg, color: colors.text }"
  >
    {{ label }}
  </span>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { CustomerStatusLabel, CustomerStatusColor } from '@/types'

const props = defineProps<{ status: number }>()

const colors = computed(() => CustomerStatusColor[props.status] || { bg: '#F3F4F6', text: '#6B7280' })
const label = computed(() => CustomerStatusLabel[props.status as keyof typeof CustomerStatusLabel] || '未知')
</script>

<style scoped>
.status-tag {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
  white-space: nowrap;
}
</style>
