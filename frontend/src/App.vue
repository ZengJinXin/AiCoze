<script setup lang="ts">
import { RouterLink, RouterView } from 'vue-router'
</script>

<template>
  <div class="app-root">
    <header class="app-nav">
      <h1><RouterLink :to="{ name: 'agents' }">AiCoze</RouterLink></h1>
      <nav class="nav-links">
        <RouterLink :to="{ name: 'agents' }">智能体</RouterLink>
        <RouterLink :to="{ name: 'settings' }">系统配置</RouterLink>
      </nav>
    </header>
    <RouterView />
  </div>
</template>
