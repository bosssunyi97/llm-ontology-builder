<template>
  <div class="app-container ontology-apply">
    <el-card class="box-card" style="margin-bottom: 12px;">
      <el-form :model="queryParams" size="small" :inline="true">
        <el-form-item label="本体名称">
          <el-input
            v-model="queryParams.ontologyName"
            placeholder="请输入本体名称"
            clearable
            style="width: 200px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item label="数据源">
          <el-input
            v-model="queryParams.dsName"
            placeholder="请输入数据源名称"
            clearable
            style="width: 200px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
          <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="box-card">
      <el-table v-loading="loading" :data="filteredList">
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column label="本体名称" prop="ontologyName" min-width="180" show-overflow-tooltip />
        <el-table-column label="数据源" prop="dsName" min-width="160" show-overflow-tooltip>
          <template slot-scope="scope">
            {{ scope.row.dsName || scope.row.dsId || "-" }}
          </template>
        </el-table-column>
        <el-table-column label="数据库类型" prop="dbType" width="110" />
        <el-table-column label="版本" prop="ontologyVersion" width="80" />
        <el-table-column label="对象类" prop="objectCount" width="80" align="center" />
        <el-table-column label="关系类" prop="relationCount" width="80" align="center" />
        <el-table-column label="行动类" prop="actionCount" width="80" align="center" />
        <el-table-column label="业务域" prop="domainCount" width="80" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template>
            <el-tag size="mini" type="success">已发布</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" prop="publishTime" width="170" />
        <el-table-column label="操作" align="center" width="120" fixed="right">
          <template slot-scope="scope">
            <el-button size="mini" type="text" icon="el-icon-view" @click="goPreview(scope.row)">预览</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!loading && filteredList.length === 0" class="empty-hint">
        暂无已发布本体，请先在「本体预览」中发布
      </div>
    </el-card>
  </div>
</template>

<script>
import { listPublishedOntology } from "../api";

export default {
  name: "OntologyApply",
  data() {
    return {
      loading: false,
      list: [],
      queryParams: {
        ontologyName: "",
        dsName: ""
      }
    };
  },
  computed: {
    filteredList() {
      const name = (this.queryParams.ontologyName || "").trim().toLowerCase();
      const ds = (this.queryParams.dsName || "").trim().toLowerCase();
      return this.list.filter(row => {
        const matchName = !name || (row.ontologyName || "").toLowerCase().includes(name);
        const matchDs = !ds || (row.dsName || "").toLowerCase().includes(ds) || (row.dsId || "").toLowerCase().includes(ds);
        return matchName && matchDs;
      });
    }
  },
  created() {
    this.getList();
  },
  methods: {
    async getList() {
      this.loading = true;
      try {
        const res = await listPublishedOntology();
        if (res && res.code === 200) {
          this.list = res.data || [];
        } else {
          this.list = [];
        }
      } catch (e) {
        this.list = [];
        console.error(e);
      } finally {
        this.loading = false;
      }
    },
    handleQuery() {},
    resetQuery() {
      this.queryParams.ontologyName = "";
      this.queryParams.dsName = "";
    },
    goPreview(row) {
      this.$router.push({ path: "/ontologyBuilder/preview", query: { dsId: row.dsId } });
    }
  }
};
</script>

<style scoped lang="scss">
.ontology-apply {
  .empty-hint {
    text-align: center;
    color: #909399;
    font-size: 13px;
    padding: 24px 0 8px;
  }
}
</style>
