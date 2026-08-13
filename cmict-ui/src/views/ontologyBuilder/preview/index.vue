<template>
  <div v-loading="loading" class="ontology-preview">
    <!-- 顶部 -->
    <div class="preview-toolbar">
      <span class="toolbar-label">数据源</span>
      <el-select
        v-model="dsId"
        placeholder="请选择数据源"
        filterable
        clearable
        size="small"
        style="width: 240px"
        @change="loadMacro"
      >
        <el-option
          v-for="ds in dataSourceList"
          :key="ds.id"
          :label="ds.dsName"
          :value="ds.id"
        />
      </el-select>
      <el-button size="small" icon="el-icon-refresh" :disabled="!dsId" @click="loadMacro">刷新</el-button>
    </div>

    <!-- 空态 -->
    <div v-if="!loading && dsId && !hasOntology" class="empty-state">
      <i class="el-icon-document-delete" />
      <p>请先构建</p>
      <el-button type="primary" @click="goGenerate">去生成本体</el-button>
    </div>

    <div v-else-if="!loading && !dsId" class="empty-state">
      <i class="el-icon-connection" />
      <p>请选择数据源查看本体拓扑</p>
    </div>

    <!-- 拓扑工作台 -->
    <div v-else-if="hasOntology" class="graph-workbench">
      <!-- 左侧筛选 -->
      <div class="left-panel">
        <h3>本体图谱</h3>

        <div class="legend-section">
          <h4>节点类型</h4>
          <div class="legend-item">
            <div class="legend-shape rect object" /> 对象类
          </div>
          <div class="legend-item">
            <div class="legend-shape diamond relation" /> 关系类
          </div>
          <div class="legend-item">
            <div class="legend-shape hex action" /> 行动类
          </div>
        </div>

        <div class="legend-section">
          <h4>业务域</h4>
          <button
            v-for="d in domainList"
            :key="d.id"
            class="filter-btn"
            :class="{ active: activeDomains.has(d.id) }"
            @click="toggleDomain(d.id)"
          >
            {{ d.name }}
            <span class="count">{{ domainNodeCount(d.id) }}</span>
            <span class="legend-dot" :style="{ background: domainColor(d.id) }" />
          </button>
        </div>

        <div class="legend-section">
          <h4>快捷视图</h4>
          <button class="filter-btn" :class="{ active: preset === 'all' }" @click="setPreset('all')">全部节点</button>
          <button class="filter-btn" :class="{ active: preset === 'objects' }" @click="setPreset('objects')">仅对象类</button>
        </div>
      </div>

      <!-- 中间图 -->
      <div class="graph-area">
        <div class="graph-toolbar">
          <button class="tbtn" @click="resetView">重置视图</button>
          <button class="tbtn" @click="toggleLabels">{{ showLabels ? "隐藏" : "显示" }}关系标签</button>
        </div>
        <svg ref="graphSvg" class="graph-svg" />
        <div class="graph-info">
          节点: {{ visibleNodeCount }} · 关系: {{ visibleLinkCount }} · 点击节点查看详情
        </div>
      </div>

      <!-- 右侧详情 -->
      <div class="right-panel" :class="{ collapsed: !selectedNode }">
        <template v-if="selectedNode">
          <div class="detail-header">
            <h3>{{ selectedNode.cn }}</h3>
            <div class="en">{{ selectedNode.en }}</div>
            <span class="type-tag" :style="typeTagStyle(selectedNode.type)">
              {{ typeLabel(selectedNode.type) }}
            </span>
          </div>
          <div class="detail-body">
            <div v-if="selectedNode.domain">
              <h4>所属域</h4>
              <div class="detail-text">{{ selectedNode.domain }}</div>
            </div>
            <div v-if="selectedNode.table">
              <h4>数据表</h4>
              <div class="detail-row">
                <span class="dl">表名</span>
                <span class="dv mono">{{ selectedNode.table }}</span>
              </div>
              <div v-if="selectedNode.pk" class="detail-row">
                <span class="dl">主键</span>
                <span class="dv">{{ selectedNode.pk }}</span>
              </div>
              <div v-if="selectedNode.colCount != null" class="detail-row">
                <span class="dl">字段数</span>
                <span class="dv">{{ selectedNode.colCount }}</span>
              </div>
            </div>
            <div v-if="selectedNode.desc">
              <h4>描述</h4>
              <div class="detail-text">{{ selectedNode.desc }}</div>
            </div>
            <div v-if="nodeRelations.length">
              <h4>关联关系 ({{ nodeRelations.length }})</h4>
              <div v-for="r in nodeRelations" :key="r.id" class="rel-card">
                <div class="rel-path">
                  {{ r.fromCn }}
                  <span class="rel-arrow">──{{ r.label }}──▶</span>
                  {{ r.toCn }}
                </div>
                <div v-if="r.desc || r.cardinality" class="rel-desc">
                  {{ r.desc }}<template v-if="r.cardinality"> · {{ r.cardinality }}</template>
                </div>
              </div>
            </div>
            <div v-if="nodeActions.length">
              <h4>关联行动 ({{ nodeActions.length }})</h4>
              <div v-for="a in nodeActions" :key="a.id" class="action-card">
                <div class="act-name">{{ a.cn }}</div>
                <div v-if="a.desc" class="act-desc">{{ a.desc }}</div>
              </div>
            </div>
            <div v-if="selectedNode.properties && selectedNode.properties.length">
              <h4>属性 ({{ selectedNode.properties.length }})</h4>
              <div v-for="p in selectedNode.properties.slice(0, 20)" :key="p.id" class="detail-row">
                <span class="dl">{{ p.name }}</span>
                <span class="dv mono">{{ p.physical && p.physical.column }}</span>
              </div>
              <div v-if="selectedNode.properties.length > 20" class="detail-text muted">
                还有 {{ selectedNode.properties.length - 20 }} 个属性…
              </div>
            </div>
          </div>
        </template>
        <div v-else class="detail-empty">点击节点查看详情</div>
      </div>
    </div>
  </div>
</template>

<script>
import { dataSourceList } from "@/views/metricsplatform/indicator/api";
import { getOntologyMacro } from "./api";
import { loadD3 } from "./loadD3";

const DOMAIN_PALETTE = [
  "#0033FF", "#13C2C2", "#7B61FF", "#EB2F96", "#52C41A",
  "#FA8C16", "#F5222D", "#2F54EB", "#FA541C", "#1890FF", "#BFBFBF"
];

export default {
  name: "OntologyPreview",
  data() {
    return {
      loading: false,
      dataSourceList: [],
      dsId: null,
      hasOntology: false,
      macro: null,

      domainList: [],
      domainColorMap: {},
      objectMap: {},

      activeDomains: new Set(),
      preset: "all",
      showLabels: true,
      selectedNode: null,

      d3: null,
      sim: null,
      zoomBehavior: null,
      g: null,
      resizeHandler: null
    };
  },
  computed: {
    visibleNodeCount() {
      return this.computeVisibleNodes().length;
    },
    visibleLinkCount() {
      return this.computeVisibleLinks(this.computeVisibleNodes()).length;
    },
    nodeRelations() {
      if (!this.selectedNode || !this.macro) return [];
      const nid = this.selectedNode.id;
      const rels = this.macro.relations || [];
      return rels
        .filter(r => {
          const from = (r.source && r.source.objectId) || r.from;
          const to = (r.target && r.target.objectId) || r.to;
          return from === nid || to === nid;
        })
        .map(r => {
          const from = (r.source && r.source.objectId) || r.from;
          const to = (r.target && r.target.objectId) || r.to;
          return {
            id: r.id,
            fromCn: this.objectMap[from]?.cn || from,
            toCn: this.objectMap[to]?.cn || to,
            label: r.name || r.cn,
            desc: r.description || r.desc,
            cardinality: r.cardinality
          };
        });
    },
    nodeActions() {
      if (!this.selectedNode || !this.macro) return [];
      const nid = this.selectedNode.id;
      const actions = this.macro.actions || [];
      return actions
        .filter(a => {
          const target = a.target || (a.outputs && a.outputs[0]) || (a.inputs && a.inputs[0]);
          return target === nid;
        })
        .map(a => ({
          id: a.id,
          cn: a.name || a.cn,
          desc: a.description || a.desc
        }));
    }
  },
  created() {
    this.loadDataSources();
    const qDsId = this.$route.query.dsId;
    if (qDsId) {
      this.dsId = Number(qDsId) || qDsId;
    }
  },
  mounted() {
    this.initD3();
  },
  beforeDestroy() {
    if (this.resizeHandler) {
      window.removeEventListener("resize", this.resizeHandler);
    }
    if (this.sim) this.sim.stop();
  },
  methods: {
    async initD3() {
      try {
        this.d3 = await loadD3();
        this.resizeHandler = () => {
          if (this.hasOntology) this.renderGraph();
        };
        window.addEventListener("resize", this.resizeHandler);
        if (this.dsId) this.loadMacro();
      } catch (e) {
        this.$message.error("D3 库加载失败");
        console.error(e);
      }
    },

    async loadDataSources() {
      try {
        const res = await dataSourceList();
        if (res && res.code === 200) {
          this.dataSourceList = res.data || [];
        }
      } catch (e) {
        console.error("加载数据源失败", e);
      }
    },

    async loadMacro() {
      if (!this.dsId) {
        this.hasOntology = false;
        this.macro = null;
        return;
      }
      this.loading = true;
      this.selectedNode = null;
      try {
        const res = await getOntologyMacro({ dsId: this.dsId });
        if (res && res.code === 200 && res.data) {
          this.macro = res.data;
          this.hasOntology = true;
          this.buildIndex();
          this.$nextTick(() => this.renderGraph());
        } else {
          this.hasOntology = false;
          this.macro = null;
        }
      } catch (e) {
        this.hasOntology = false;
        this.macro = null;
        console.error(e);
      } finally {
        this.loading = false;
      }
    },

    buildIndex() {
      const domains = this.macro.domains || [];
      this.domainList = domains;
      this.domainColorMap = {};
      domains.forEach((d, i) => {
        this.domainColorMap[d.id] = DOMAIN_PALETTE[i % DOMAIN_PALETTE.length];
      });
      this.activeDomains = new Set(domains.map(d => d.id));

      this.objectMap = {};
      (this.macro.objects || []).forEach(o => {
        const domain = domains.find(d => d.id === o.domainId);
        const pkProp = (o.properties || []).find(p => p.role === "IDENTIFIER");
        this.objectMap[o.id] = {
          id: o.id,
          cn: o.name,
          en: (o.grounding && o.grounding.primaryTable) || o.id,
          table: o.grounding && o.grounding.primaryTable,
          pk: (o.grounding && o.grounding.primaryKey && o.grounding.primaryKey.column) ||
            (pkProp && pkProp.physical && pkProp.physical.column),
          colCount: (o.properties || []).length,
          desc: o.description || (o.semantic && o.semantic.businessDefinition),
          domain: domain ? domain.name : "",
          domainId: o.domainId,
          properties: o.properties || [],
          type: "object",
          raw: o
        };
      });
    },

    domainColor(domainId) {
      return this.domainColorMap[domainId] || "#0033FF";
    },

    domainNodeCount(domainId) {
      return (this.macro.objects || []).filter(o => o.domainId === domainId).length;
    },

    toggleDomain(domainId) {
      const s = new Set(this.activeDomains);
      if (s.has(domainId)) s.delete(domainId);
      else s.add(domainId);
      this.activeDomains = s;
      this.preset = "custom";
      this.selectedNode = null;
      this.renderGraph();
    },

    setPreset(p) {
      this.preset = p;
      if (p === "all") {
        this.activeDomains = new Set(this.domainList.map(d => d.id));
      }
      this.selectedNode = null;
      this.renderGraph();
    },

    computeVisibleNodes() {
      if (!this.macro) return [];
      const objects = this.macro.objects || [];
      const relations = this.macro.relations || [];
      const actions = this.macro.actions || [];

      const objNodes = objects
        .filter(o => this.activeDomains.has(o.domainId))
        .map(o => {
          const m = this.objectMap[o.id];
          return { ...m, type: "object" };
        });

      if (this.preset === "objects") {
        return objNodes;
      }

      const objIds = new Set(objNodes.map(n => n.id));

      const relNodes = relations
        .filter(r => {
          const from = (r.source && r.source.objectId) || r.from;
          const to = (r.target && r.target.objectId) || r.to;
          return objIds.has(from) && objIds.has(to);
        })
        .map(r => ({
          id: r.id,
          cn: r.name,
          en: r.id,
          type: "relation",
          domain: "",
          desc: r.description
        }));

      const actNodes = actions
        .filter(a => {
          const target = a.target || (a.outputs && a.outputs[0]);
          return target && objIds.has(target);
        })
        .map(a => ({
          id: a.id,
          cn: a.name,
          en: a.id,
          type: "action",
          domain: "",
          desc: a.description,
          target: a.target || (a.outputs && a.outputs[0])
        }));

      return [...objNodes, ...relNodes, ...actNodes];
    },

    computeVisibleLinks(nodes) {
      if (!this.macro) return [];
      const nodeIds = new Set(nodes.map(n => n.id));
      const links = [];
      const relations = this.macro.relations || [];
      const actions = this.macro.actions || [];

      relations.forEach(r => {
        const from = (r.source && r.source.objectId) || r.from;
        const to = (r.target && r.target.objectId) || r.to;
        if (nodeIds.has(from) && nodeIds.has(to)) {
          links.push({
            id: r.id,
            source: from,
            target: to,
            label: r.name,
            isAction: false
          });
        }
      });

      actions.forEach(a => {
        const target = a.target || (a.outputs && a.outputs[0]);
        if (target && nodeIds.has(target) && nodeIds.has(a.id)) {
          links.push({
            id: a.id + "_link",
            source: target,
            target: a.id,
            label: a.name,
            isAction: true
          });
        }
      });

      return links;
    },

    renderGraph() {
      if (!this.d3 || !this.$refs.graphSvg || !this.macro) return;

      const d3 = this.d3;
      const svgNode = this.$refs.graphSvg;
      const parent = svgNode.parentElement;
      if (!parent) return;

      d3.select(svgNode).selectAll("*").remove();

      const W = parent.clientWidth;
      const H = parent.clientHeight;
      svgNode.setAttribute("width", W);
      svgNode.setAttribute("height", H);

      this.zoomBehavior = d3.zoom().scaleExtent([0.2, 4]).on("zoom", e => {
        this.g.attr("transform", e.transform);
      });
      const svgEl = d3.select(svgNode).call(this.zoomBehavior);
      this.g = svgEl.append("g");

      const defs = this.g.append("defs");
      defs.append("marker").attr("id", "arrow").attr("viewBox", "0 -5 10 10")
        .attr("refX", 10).attr("refY", 0).attr("markerWidth", 5).attr("markerHeight", 5).attr("orient", "auto")
        .append("path").attr("d", "M0,-4L10,0L0,4").attr("fill", "#bbb");
      defs.append("marker").attr("id", "arrow-hl").attr("viewBox", "0 -5 10 10")
        .attr("refX", 10).attr("refY", 0).attr("markerWidth", 5).attr("markerHeight", 5).attr("orient", "auto")
        .append("path").attr("d", "M0,-4L10,0L0,4").attr("fill", "#fa8c16");

      const nodes = this.computeVisibleNodes().map(d => ({ ...d }));
      const links = this.computeVisibleLinks(nodes).map(l => ({ ...l }));

      if (this.sim) this.sim.stop();

      this.sim = d3.forceSimulation(nodes)
        .force("link", d3.forceLink(links).id(d => d.id).distance(d => d.isAction ? 80 : 160).strength(0.5))
        .force("charge", d3.forceManyBody().strength(d => d.type === "object" ? -600 : -200))
        .force("center", d3.forceCenter(W / 2, H / 2))
        .force("collision", d3.forceCollide().radius(d => d.type === "object" ? 55 : 30))
        .force("x", d3.forceX(W / 2).strength(0.03))
        .force("y", d3.forceY(H / 2).strength(0.03));

      const linkG = this.g.append("g").selectAll("g").data(links).enter().append("g").attr("class", "link-group");
      linkG.append("line").attr("class", "link-line")
        .attr("marker-end", "url(#arrow)")
        .attr("stroke-dasharray", d => d.isAction ? "4,3" : "none");
      linkG.append("text").attr("class", "link-label")
        .attr("dy", -6).text(d => this.showLabels ? d.label : "");

      const vm = this;
      const nodeG = this.g.append("g").selectAll("g").data(nodes).enter().append("g").attr("class", "node-group")
        .call(d3.drag()
          .on("start", (e, d) => vm.dragStart(e, d))
          .on("drag", (e, d) => vm.dragMove(e, d))
          .on("end", (e, d) => vm.dragEnd(e, d)));

      nodeG.each(function(d) {
        const el = d3.select(this);
        if (d.type === "object") {
          const w = 110; const h = 44; const r = 8;
          const stroke = vm.domainColorMap[d.domainId] || "#0033FF";
          el.append("rect").attr("class", "node-rect")
            .attr("width", w).attr("height", h).attr("rx", r).attr("ry", r)
            .attr("x", -w / 2).attr("y", -h / 2)
            .attr("fill", "#fff").attr("stroke", stroke).attr("stroke-width", 2);
          el.append("text").attr("class", "node-label-cn").attr("dy", -4)
            .text(d.cn.length > 8 ? d.cn.slice(0, 8) + "…" : d.cn);
          el.append("text").attr("class", "node-label-en").attr("dy", 12)
            .text(d.en && d.en.length > 18 ? d.en.slice(0, 18) + "…" : d.en);
        } else if (d.type === "relation") {
          const s = 10;
          el.append("rect").attr("class", "node-rect")
            .attr("width", s * 2).attr("height", s * 2).attr("rx", 3)
            .attr("x", -s).attr("y", -s).attr("transform", "rotate(45)")
            .attr("fill", "#fff7e6").attr("stroke", "#fa8c16").attr("stroke-width", 1.5);
          el.append("text").attr("class", "node-label-cn").attr("dy", 22).attr("font-size", 9).text(d.cn);
        } else if (d.type === "action") {
          const w = 16; const h = 12;
          const pts = `${-w / 2},0 ${-w / 4},${-h / 2} ${w / 4},${-h / 2} ${w / 2},0 ${w / 4},${h / 2} ${-w / 4},${h / 2}`;
          el.append("polygon").attr("class", "node-rect")
            .attr("points", pts)
            .attr("fill", "#f6ffed").attr("stroke", "#52c41a").attr("stroke-width", 1.5);
          el.append("text").attr("class", "node-label-cn").attr("dy", 20).attr("font-size", 9).text(d.cn);
        }
      });

      nodeG.on("click", (e, d) => {
        e.stopPropagation();
        const connected = new Set([d.id]);
        links.forEach(l => {
          const sid = typeof l.source === "object" ? l.source.id : l.source;
          const tid = typeof l.target === "object" ? l.target.id : l.target;
          if (sid === d.id) connected.add(tid);
          if (tid === d.id) connected.add(sid);
        });
        nodeG.classed("dimmed", n => !connected.has(n.id));
        linkG.classed("dimmed", l => {
          const sid = typeof l.source === "object" ? l.source.id : l.source;
          const tid = typeof l.target === "object" ? l.target.id : l.target;
          return !(sid === d.id || tid === d.id);
        });
        linkG.select("line").classed("highlighted", l => {
          const sid = typeof l.source === "object" ? l.source.id : l.source;
          const tid = typeof l.target === "object" ? l.target.id : l.target;
          return sid === d.id || tid === d.id;
        });
        linkG.select("text").classed("highlighted", l => {
          const sid = typeof l.source === "object" ? l.source.id : l.source;
          const tid = typeof l.target === "object" ? l.target.id : l.target;
          return sid === d.id || tid === d.id;
        });
        vm.selectedNode = d.type === "object" ? { ...vm.objectMap[d.id], type: d.type } : d;
      });

      svgEl.on("click", () => {
        nodeG.classed("dimmed", false);
        linkG.classed("dimmed", false);
        linkG.select("line").classed("highlighted", false);
        linkG.select("text").classed("highlighted", false);
        vm.selectedNode = null;
      });

      this.sim.on("tick", () => {
        linkG.select("line")
          .attr("x1", d => d.source.x).attr("y1", d => d.source.y)
          .attr("x2", d => d.target.x).attr("y2", d => d.target.y);
        linkG.select("text")
          .attr("x", d => (d.source.x + d.target.x) / 2)
          .attr("y", d => (d.source.y + d.target.y) / 2);
        nodeG.attr("transform", d => `translate(${d.x},${d.y})`);
      });
    },

    dragStart(e, d) {
      if (!e.active) this.sim.alphaTarget(0.3).restart();
      d.fx = d.x;
      d.fy = d.y;
    },

    dragMove(e, d) {
      d.fx = e.x;
      d.fy = e.y;
    },

    dragEnd(e, d) {
      if (!e.active) this.sim.alphaTarget(0);
      d.fx = null;
      d.fy = null;
    },

    resetView() {
      if (!this.d3 || !this.zoomBehavior) return;
      this.d3.select(this.$refs.graphSvg)
        .transition().duration(500)
        .call(this.zoomBehavior.transform, this.d3.zoomIdentity);
    },

    toggleLabels() {
      this.showLabels = !this.showLabels;
      this.renderGraph();
    },

    typeTagStyle(type) {
      const styles = {
        object: { background: "#e6f0ff", color: "#0033FF" },
        relation: { background: "#fff7e6", color: "#fa8c16" },
        action: { background: "#f6ffed", color: "#52c41a" }
      };
      return styles[type] || {};
    },

    typeLabel(type) {
      return { object: "对象类", relation: "关系类", action: "行动类" }[type] || type;
    },

    goGenerate() {
      this.$router.push({ path: "/ontologyBuilder/generate", query: { dsId: this.dsId } });
    }
  }
};
</script>

<style scoped lang="scss">
.ontology-preview {
  height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
  background: #f0f2f5;
}

.preview-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 20px;
  background: #fff;
  border-bottom: 1px solid #e8e8e8;
  flex-shrink: 0;
}

.toolbar-label {
  font-size: 13px;
  color: #606266;
}

.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #c0c4cc;
  i { font-size: 56px; margin-bottom: 16px; }
  p { font-size: 14px; margin-bottom: 16px; color: #909399; }
}

.graph-workbench {
  flex: 1;
  display: flex;
  overflow: hidden;
  min-height: 0;
}

.left-panel {
  width: 220px;
  background: #fff;
  border-right: 1px solid #e8e8e8;
  padding: 20px 16px;
  overflow-y: auto;
  flex-shrink: 0;

  h3 { font-size: 14px; font-weight: 600; margin-bottom: 12px; color: #1a1a1a; }
}

.legend-section {
  margin-bottom: 20px;
  h4 {
    font-size: 11px;
    color: #999;
    text-transform: uppercase;
    letter-spacing: 1px;
    margin-bottom: 8px;
  }
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 0;
  font-size: 12px;
  color: #555;
}

.legend-shape {
  width: 20px;
  height: 14px;
  flex-shrink: 0;
  &.rect { border-radius: 3px; border: 2px solid; }
  &.rect.object { background: #e6f0ff; border-color: #0033FF; }
  &.diamond {
    transform: rotate(45deg);
    width: 12px;
    height: 12px;
    border: 2px solid;
  }
  &.diamond.relation { background: #fff7e6; border-color: #fa8c16; }
  &.hex {
    clip-path: polygon(25% 0%, 75% 0%, 100% 50%, 75% 100%, 25% 100%, 0% 50%);
    width: 18px;
    background: #f6ffed;
    border: none;
  }
}

.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex-shrink: 0;
  float: right;
  margin-top: 3px;
}

.filter-btn {
  display: block;
  width: 100%;
  padding: 6px 10px;
  margin-bottom: 4px;
  border: 1px solid #e8e8e8;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  font-size: 12px;
  text-align: left;
  transition: all 0.15s;
  &:hover { border-color: #0033FF; color: #0033FF; }
  &.active { background: #0033FF; color: #fff; border-color: #0033FF; }
  .count { float: right; opacity: 0.6; margin-right: 4px; }
}

.graph-area {
  flex: 1;
  position: relative;
  background: #fafbfc;
  overflow: hidden;
  min-width: 0;
}

.graph-toolbar {
  position: absolute;
  top: 16px;
  left: 16px;
  z-index: 10;
  display: flex;
  gap: 6px;
}

.tbtn {
  padding: 5px 12px;
  background: #fff;
  border: 1px solid #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  font-size: 11px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
  &:hover { border-color: #0033FF; color: #0033FF; }
}

.graph-info {
  position: absolute;
  bottom: 16px;
  left: 16px;
  z-index: 10;
  background: rgba(255, 255, 255, 0.95);
  padding: 6px 14px;
  border-radius: 6px;
  font-size: 11px;
  color: #888;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
}

.graph-svg {
  width: 100%;
  height: 100%;
  display: block;
}

.right-panel {
  width: 300px;
  background: #fff;
  border-left: 1px solid #e8e8e8;
  overflow-y: auto;
  flex-shrink: 0;
  transition: width 0.2s;
  &.collapsed { width: 300px; }
}

.detail-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #ccc;
  font-size: 13px;
}

.detail-header {
  padding: 20px;
  border-bottom: 1px solid #f0f0f0;
  h3 { font-size: 16px; font-weight: 600; }
  .en {
    font-size: 11px;
    color: #999;
    margin-top: 4px;
    font-family: "SF Mono", Monaco, monospace;
  }
}

.type-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  margin-top: 8px;
}

.detail-body {
  padding: 16px 20px;
  h4 {
    font-size: 12px;
    font-weight: 600;
    color: #666;
    margin-bottom: 8px;
    margin-top: 16px;
    &:first-child { margin-top: 0; }
  }
}

.detail-text {
  font-size: 12px;
  color: #555;
  line-height: 1.6;
  &.muted { color: #999; }
}

.detail-row {
  display: flex;
  justify-content: space-between;
  padding: 3px 0;
  font-size: 12px;
  .dl { color: #999; }
  .dv {
    color: #333;
    font-weight: 500;
    max-width: 160px;
    text-align: right;
    &.mono { font-family: monospace; font-size: 11px; }
  }
}

.rel-card {
  padding: 8px 10px;
  margin-bottom: 6px;
  background: #f8f9fa;
  border-radius: 6px;
  font-size: 12px;
  border-left: 3px solid #0033FF;
}

.rel-path { font-weight: 500; color: #333; }
.rel-arrow { color: #fa8c16; }
.rel-desc { font-size: 11px; color: #888; margin-top: 2px; }

.action-card {
  padding: 8px 10px;
  margin-bottom: 6px;
  background: #fff7e6;
  border-radius: 6px;
  font-size: 12px;
  border-left: 3px solid #fa8c16;
}

.act-name { font-weight: 500; color: #333; }
.act-desc { font-size: 11px; color: #888; margin-top: 2px; }
</style>

<style lang="scss">
/* D3 SVG 全局样式（不可 scoped） */
.ontology-preview {
  .link-line {
    stroke: #d0d0d0;
    stroke-width: 1.5;
    fill: none;
    &.highlighted { stroke: #fa8c16; stroke-width: 2.5; }
  }
  .link-label {
    font-size: 10px;
    fill: #999;
    text-anchor: middle;
    &.highlighted { fill: #fa8c16; font-weight: 600; }
  }
  .node-group { cursor: pointer; }
  .node-rect { transition: all 0.2s; }
  .node-group:hover .node-rect { filter: brightness(1.05); }
  .node-label-cn {
    font-size: 12px;
    font-weight: 600;
    fill: #1a1a1a;
    text-anchor: middle;
    pointer-events: none;
  }
  .node-label-en {
    font-size: 9px;
    fill: #888;
    text-anchor: middle;
    pointer-events: none;
    font-family: "SF Mono", Monaco, monospace;
  }
  .node-group.dimmed { opacity: 0.15; }
  .link-group.dimmed { opacity: 0.08; }
}
</style>
