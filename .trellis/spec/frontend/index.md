# Frontend Development Guidelines

> Vue 3.4 + TypeScript + Element Plus + Pinia — CRM frontend for TikPhone.

---

## Guidelines Index

| Guide | Description |
|-------|-------------|
| [Directory Structure](./directory-structure.md) | Project layout, where new files go |
| [Component Guidelines](./component-guidelines.md) | `<script setup>` patterns, Element Plus usage, forms, tables |
| [Composables & Shared Logic](./composables-guidelines.md) | When to use composables vs Pinia stores |
| [State Management](./state-management.md) | Pinia setup stores, API integration, loading states |
| [Quality Guidelines](./quality-guidelines.md) | Required patterns, forbidden patterns, review checklist |
| [Type Safety](./type-safety.md) | TypeScript interfaces, enums, API types |

---

## Quick Reference

- **Framework**: Vue 3.4 with Composition API (`<script setup lang="ts">`)
- **UI**: Element Plus 2.7 with global icon registration
- **State**: Pinia 2.1 (setup stores)
- **HTTP**: Axios with interceptors (auth token + error unwrapping)
- **Build**: Vite 5.3, TypeScript 5.5
- **Auto-imports**: `unplugin-auto-import` (vue, vue-router, pinia APIs) + `unplugin-vue-components` (Element Plus)
- **Styling**: Scoped SCSS with global overrides
- **Path alias**: `@` → `src`

**Language**: All documentation in **English**. UI text (labels, messages) in **Chinese** for the Nigerian Chinese-speaking market.
