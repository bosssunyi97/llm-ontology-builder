<template>
  <div class="app-container data-source">
    <el-card class="box-card">
      <div class="search-area">
        <div class="search-form">
          <div class="form-item">
            <span class="label">数据源标题：</span>
            <el-input
              v-model="searchForm.dsName"
              placeholder="请输入数据源标题"
              class="input-item"
              clearable
            />
          </div>
          <div class="form-item">
            <span class="label">数据源类型：</span>
            <el-select
              v-model="searchForm.dbType"
              placeholder="请选择数据源类型"
              class="input-item"
              style="width: 180px"
              clearable
            >
              <el-option
                v-for="item in databaseList"
                :key="item.dictValue"
                :label="item.dictLabel"
                :value="item.dictValue"
              />
            </el-select>
          </div>
          <div class="form-item">
            <el-button type="primary" @click="search">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
        </div>
      </div>
    </el-card>

    <el-card class="box-card" style="margin-top: 15px">
      <el-row :gutter="20">
        <el-table
          ref="multipleTableRef"
          v-loading="loading"
          :data="tableData"
          :row-key="getRowKey"
          style="width: 100%"
          height="500"
        >
          <el-table-column
            prop="dsName"
            label="数据源标题"
            show-overflow-tooltip
          />
          <el-table-column
            prop="dbType"
            label="数据库类型"
            show-overflow-tooltip
          />
          <el-table-column
            prop="jdbcUrl"
            label="地址"
            show-overflow-tooltip
          />
          <el-table-column
            prop="createTime"
            label="创建时间"
            show-overflow-tooltip
          />
          <el-table-column fixed="right" label="操作" width="280">
            <template slot-scope="scope">
              <el-button
                type="text"
                size="mini"
                @click.prevent="detail(scope.row)"
              >
                详情
              </el-button>
              <el-button
                type="text"
                size="mini"
                @click="handleTest(scope.row)"
              >
                连通测试
              </el-button>
              <el-button
                type="text"
                size="mini"
                @click="handleScan(scope.row)"
              >
                扫描数据源
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-row>

      <el-row class="mt-4 flex-row-reverse">
        <el-pagination
          :current-page="currentPage"
          :page-size="10"
          background
          layout="total, prev, pager, next, jumper"
          :total="total"
          @current-change="handleCurrentChange"
        />
      </el-row>
    </el-card>

    <AddEdit
      ref="addEditRef"
      :visible.sync="dialogVisible"
      :databaseList="databaseList"
      :initialData="editData"
      :isEdit="false"
      :isDetail="true"
      @success="handleSuccess"
    />
  </div>
</template>

<script>
import AddEdit from "@/views/metricsplatform/dataSource/components/AddEdit.vue";
import { goScanPage } from "@/utils/dsRouteContext";
import {
  getDataSourceApi,
  dictDataList,
  getDataSourceDetailApi,
  connectivityTest
} from "@/views/metricsplatform/dataSource/api";

export default {
  name: "OntologyDataSourceScan",
  components: { AddEdit },
  data() {
    return {
      databaseList: [],
      searchForm: {
        dsName: "",
        dbType: ""
      },
      tableData: [],
      loading: false,
      currentPage: 1,
      total: 0,
      dialogVisible: false,
      editData: null
    };
  },
  created() {
    this.getDatabaseList();
    this.handleSearch();
  },
  methods: {
    getRowKey(row) {
      return row.id;
    },
    async getDatabaseList() {
      try {
        const res = await dictDataList();
        if (res && res.code === 200) {
          this.databaseList = res.data || [];
        }
      } catch (e) {
        console.error("获取数据库列表失败", e);
      }
    },
    search() {
      this.currentPage = 1;
      this.handleSearch();
    },
    async handleSearch() {
      try {
        this.loading = true;
        const res = await getDataSourceApi({
          ...this.searchForm,
          currentPage: this.currentPage,
          pageSize: 10
        });
        if (res && res.code === 200) {
          this.tableData = (res.data && res.data.records) || [];
          this.total = Number((res.data && (res.data.total || res.data.totalCount)) || 0);
        }
      } catch (e) {
        console.error("查询失败，请稍后重试", e);
      } finally {
        this.loading = false;
      }
    },
    handleReset() {
      this.searchForm.dsName = "";
      this.searchForm.dbType = "";
      this.currentPage = 1;
      this.handleSearch();
    },
    handleCurrentChange(val) {
      this.currentPage = val;
      this.handleSearch();
    },
    async detail(row) {
      const res = await getDataSourceDetailApi({ id: String(row.id) });
      if (res && res.code === 200) {
        this.editData = res.data;
        this.dialogVisible = true;
      }
    },
    handleSuccess() {
      this.currentPage = 1;
      this.handleSearch();
    },
    handleScan(row) {
      goScanPage(this.$router, { dsId: row.id, dsName: row.dsName });
    },
    async handleTest(row) {
      try {
        const res = await connectivityTest({ id: row.id });
        if (res && res.code === 200) {
          this.$message.success((res.msg || res.message) || "测试连接成功");
        } else if (res && (res.msg || res.message)) {
          this.$message.error(res.msg || res.message);
        }
      } catch (e) {
        console.error("连通测试失败", e);
      }
    }
  }
};
</script>

<style scoped lang="scss">
.el-card {
  border: 0;
}
.data-source {
  height: 100%;
}
.search-form {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
}
.form-item {
  display: flex;
  align-items: center;
  margin-right: 20px;
}
.label {
  white-space: nowrap;
  margin-right: 8px;
}
.mt-4 {
  margin-top: 16px;
}
.flex-row-reverse {
  display: flex;
  justify-content: flex-end;
}
</style>
