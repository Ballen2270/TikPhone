# Component Guidelines

> `<script setup lang="ts">`, Element Plus patterns, forms, tables, dialogs.

---

## Component Structure

Every Vue component uses the Composition API with `<script setup lang="ts">`:

```vue
<script setup lang="ts">
// 1. Imports (stores, API, types — auto-imported Vue APIs need no import)
import { useCustomerStore } from '@/stores/customer'
import type { Customer } from '@/types'

// 2. Store / composables
const customerStore = useCustomerStore()
const router = useRouter()

// 3. Reactive state
const showDialog = ref(false)
const form = ref<Partial<Customer>>({})

// 4. Computed
const isEmpty = computed(() => customerStore.list.length === 0)

// 5. Methods
function handleSave(): void { ... }

// 6. Lifecycle
onMounted(() => {
  customerStore.fetchList()
})
</script>

<template>
  <!-- Element Plus components (auto-imported) -->
</template>

<style scoped lang="scss">
// Scoped styles
</style>
```

---

## Element Plus Patterns

### Tables with Pagination

```vue
<el-table :data="customerStore.list" v-loading="customerStore.loading" stripe>
  <el-table-column type="index" label="#" width="50" />
  <el-table-column prop="customerName" label="客户姓名" />
  <el-table-column prop="phone" label="电话" />
</el-table>

<el-pagination
  v-model:current-page="customerStore.filters.page"
  :page-size="customerStore.filters.size"
  :total="customerStore.total"
  layout="prev, pager, next"
  small
  @current-change="customerStore.fetchList()"
/>
```

- Always use `v-loading` on tables bound to store's `loading` state.
- Pagination binds `page` and `size` from store filters.

### Forms with Validation

```vue
<el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
  <el-form-item label="客户姓名" prop="customerName">
    <el-input v-model="form.customerName" placeholder="请输入" />
  </el-form-item>
</el-form>

<script setup lang="ts">
import type { FormInstance } from 'element-plus'

const formRef = ref<FormInstance>()
const rules = {
  customerName: [{ required: true, message: '请输入客户姓名', trigger: 'blur' }],
}

async function handleSubmit(): Promise<void> {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  // proceed
}
</script>
```

- Use `FormInstance` type for form refs.
- Validation rules as a reactive object, not inline.

### Dialogs

```vue
<el-dialog v-model="showDialog" title="新增客户" width="600px" destroy-on-close>
  <!-- form content -->
  <template #footer>
    <el-button @click="showDialog = false">取消</el-button>
    <el-button type="primary" :loading="saving" @click="handleSave">确定</el-button>
  </template>
</el-dialog>
```

- Use `destroy-on-close` to reset form state.
- Always provide Cancel + Confirm buttons in footer.
- Add `:loading` on confirm button during async operations.

### Icons

Icons are registered globally in `main.ts`. Use directly:

```vue
<el-icon><Plus /></el-icon>
<el-button><el-icon><Edit /></el-icon> 编辑</el-button>
```

Dynamic icon via component binding (for sidebar nav):

```vue
<el-icon :size="20"><component :is="item.icon" /></el-icon>
```

---

## User Feedback Pattern

```typescript
// Success
ElMessage.success('客户创建成功')

// Warning (validation)
ElMessage.warning('请填写客户姓名和电话号码')

// Error (API errors are auto-handled by interceptor)
ElMessage.error('操作失败')
```

API errors are automatically displayed by the Axios response interceptor — do not duplicate error messages in the component.

---

## Styling

- Use `<style scoped lang="scss">` on every component.
- BEM-like class naming: `.customer-page`, `.customer-list-panel`, `.customer-detail`.
- Global Element Plus overrides in `src/assets/styles/global.scss`.
- Color palette: `#f0f2f5` (bg), `#1a1d2e` (text), `#e5e7eb` (border), `#409eff` (primary blue).

---

## Common Mistakes

| Mistake | Correct approach |
|---------|-----------------|
| Using Options API (`export default`) | Always use `<script setup lang="ts">` |
| Importing `ref`, `computed` from Vue | Auto-imported — no explicit import needed |
| Not using `v-loading` on data tables | Always show loading state during fetches |
| Using inline styles instead of scoped SCSS | Use `<style scoped lang="scss">` |
| Not using `FormInstance` type for form refs | `const formRef = ref<FormInstance>()` |
| Duplicating API error messages | Axios interceptor handles errors — don't double-notify |

---

## Reference Files

- CustomerView (reference page): `frontend/src/views/customer/CustomerView.vue`
- LoginView (reference form): `frontend/src/views/login/LoginView.vue`
- DashboardView: `frontend/src/views/dashboard/DashboardView.vue`
- StatusTag (reference shared component): `frontend/src/components/common/StatusTag.vue`
- MainLayout: `frontend/src/components/layout/MainLayout.vue`
- AppSidebar: `frontend/src/components/layout/AppSidebar.vue`
