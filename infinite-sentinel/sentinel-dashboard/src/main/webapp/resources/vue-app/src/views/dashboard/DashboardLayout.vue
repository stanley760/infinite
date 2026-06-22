<template>
  <div id="wrapper">
    <AppHeader />
    <div id="page-wrapper">
      <router-view />
    </div>
  </div>
</template>

<script setup lang="ts">
import AppHeader from '@/components/layout/AppHeader.vue'
</script>
