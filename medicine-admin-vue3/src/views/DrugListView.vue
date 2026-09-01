<template>
  <section class="drug-page">
    <div class="page-title">
      <div>
        <h1>药品管理</h1>
        <p>维护 OTC 药品分类、SPU 主信息、SKU 规格库存、分类归属和商品图片。</p>
      </div>
      <div class="page-actions">
        <el-button :loading="loading" @click="loadAll">刷新数据</el-button>
        <el-button type="primary" @click="openSpuDialog()">新增药品</el-button>
      </div>
    </div>

    <el-alert
      class="integration-alert"
      title="当前为管理端联调版本：药品主信息与分类已支持事务保存，登录鉴权和订单业务将在后续接入。"
      type="info"
      show-icon
      :closable="false"
    />

    <el-row :gutter="16" class="summary-row">
      <el-col :span="6">
        <el-card shadow="never" class="summary-card">
          <span>有效分类</span>
          <strong>{{ activeCategoryCount }}</strong>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="summary-card">
          <span>药品 SPU</span>
          <strong>{{ spus.length }}</strong>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="summary-card">
          <span>规格 SKU</span>
          <strong>{{ skus.length }}</strong>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="summary-card warning-card">
          <span>库存预警</span>
          <strong>{{ warningSkuCount }}</strong>
        </el-card>
      </el-col>
    </el-row>

    <div class="drug-workspace" v-loading="loading">
      <el-card shadow="never" class="category-panel">
        <template #header>
          <div class="card-header">
            <div>
              <strong>药品分类</strong>
              <small>一个药品可属于多个分类</small>
            </div>
            <el-button type="primary" link @click="openCategoryDialog()">新增</el-button>
          </div>
        </template>

        <el-input
          v-model="categoryKeyword"
          clearable
          placeholder="搜索分类名称或编码"
          class="panel-search"
        />

        <div class="category-scroll-area">
          <transition-group name="category-tree" tag="div" class="category-list">
            <div
              key="all-drugs"
              class="category-item category-filter-item"
              :class="{ 'is-active': selectedCategoryId === null }"
              @click="selectCategory(null)"
            >
              <div class="category-main">
                <span class="tree-toggle-placeholder" />
                <div class="category-copy">
                  <div>
                    <span class="category-name">全部药品</span>
                    <el-tag type="primary" size="small">{{ spus.length }}</el-tag>
                  </div>
                  <small>不限制药品分类</small>
                </div>
              </div>
            </div>
            <div
              v-for="row in visibleCategoryRows"
              :key="row.category.id"
              class="category-item category-filter-item"
              :class="{ 'is-active': selectedCategoryId === row.category.id }"
              :style="{ paddingLeft: `${12 + row.depth * 18}px` }"
              @click="selectCategoryRow(row)"
            >
              <div class="category-main">
                <span
                  class="tree-toggle"
                  :class="{
                    'has-children': row.hasChildren,
                    'is-expanded': row.hasChildren && isCategoryExpanded(row.category.id)
                  }"
                  aria-hidden="true"
                >
                  {{ row.hasChildren ? '›' : '' }}
                </span>
                <div class="category-copy">
                  <div>
                    <span class="category-name">{{ row.category.name }}</span>
                    <el-tag :type="row.category.status === 1 ? 'success' : 'info'" size="small">
                      {{ row.category.status === 1 ? '启用' : '停用' }}
                    </el-tag>
                  </div>
                  <small>
                    {{ row.category.code }} · {{ categoryDrugCount(row.category.id) }} 个药品
                  </small>
                </div>
              </div>
              <div class="row-actions compact-actions">
                <el-button link @click.stop="openCategoryDialog(row.category)">编辑</el-button>
                <el-button link type="danger" @click.stop="deleteCategory(row.category)">删除</el-button>
              </div>
            </div>
          </transition-group>
          <el-empty v-if="!categories.length" :image-size="72" description="还没有药品分类">
            <el-button type="primary" @click="openCategoryDialog()">创建第一个分类</el-button>
          </el-empty>
          <el-empty
            v-else-if="!visibleCategoryRows.length"
            :image-size="64"
            description="没有匹配的分类"
          />
        </div>
      </el-card>

      <el-card v-loading="catalogLoading" shadow="never" class="spu-panel">
        <template #header>
          <div class="card-header spu-card-header">
            <div>
              <strong>药品目录</strong>
              <small v-if="selectedCategory">
                当前分类：{{ selectedCategory.name }}{{ selectedCategoryHasChildren ? '（含子分类）' : '' }}
                · {{ categorySpus.length }} 个药品
              </small>
              <small v-else>全部药品 · SPU 保存共享药品信息，规格与库存通过 SKU 管理</small>
            </div>
            <div class="table-filters">
              <el-input
                v-model="spuKeyword"
                clearable
                placeholder="通用名 / 商品名 / 编码"
              />
              <el-select v-model="spuStatusFilter" placeholder="全部状态" clearable>
                <el-option label="草稿" value="DRAFT" />
                <el-option label="在售" value="ON_SALE" />
                <el-option label="下架" value="OFF_SALE" />
              </el-select>
            </div>
          </div>
        </template>

        <el-table :data="filteredSpus" row-key="id" height="100%" stripe>
          <el-table-column label="药品" min-width="280">
            <template #default="scope">
              <div class="drug-cell">
                <el-image
                  v-if="drugCoverUrl(scope.row.id)"
                  class="drug-cover"
                  :src="drugCoverUrl(scope.row.id)"
                  :preview-src-list="[drugCoverUrl(scope.row.id)]"
                  preview-teleported
                  fit="cover"
                  lazy
                >
                  <template #error><div class="drug-cover-placeholder">暂无图片</div></template>
                </el-image>
                <div v-else class="drug-cover-placeholder">暂无图片</div>
                <div class="drug-name-cell">
                  <strong>{{ scope.row.genericName }}</strong>
                  <span>{{ scope.row.tradeName || scope.row.brandName || '暂无商品名' }}</span>
                  <small>{{ scope.row.spuCode }}</small>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="OTC" width="92">
            <template #default="scope">
              <el-tag :type="scope.row.otcType === 'OTC_A' ? 'warning' : 'success'">
                {{ scope.row.otcType === 'OTC_A' ? '甲类' : '乙类' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="分类" min-width="170">
            <template #default="scope">
              <div v-if="spuCategories(scope.row.id).length" class="tag-list">
                <el-tag
                  v-for="category in spuCategories(scope.row.id).slice(0, 3)"
                  :key="category.id"
                  size="small"
                  type="info"
                >
                  {{ category.name }}
                </el-tag>
                <span v-if="spuCategories(scope.row.id).length > 3" class="more-text">
                  +{{ spuCategories(scope.row.id).length - 3 }}
                </span>
              </div>
              <span v-else class="muted-text">未分类</span>
            </template>
          </el-table-column>
          <el-table-column label="规格/库存" width="130">
            <template #default="scope">
              <div class="stock-cell">
                <strong>{{ spuSkus(scope.row.id).length }} 个规格</strong>
                <span>可售 {{ availableStock(scope.row.id) }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="94">
            <template #default="scope">
              <el-tag :type="spuStatusType(scope.row.status)">
                {{ spuStatusLabel(scope.row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="更新时间" width="162">
            <template #default="scope">{{ formatTime(scope.row.updateTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="190" fixed="right">
            <template #default="scope">
              <el-button link type="primary" @click="openManage(scope.row)">管理</el-button>
              <el-button link @click="openSpuDialog(scope.row)">编辑</el-button>
              <el-button link type="danger" @click="deleteSpu(scope.row)">删除</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty :image-size="90" description="暂无药品数据">
              <el-button type="primary" @click="openSpuDialog()">新增 OTC 药品</el-button>
            </el-empty>
          </template>
        </el-table>
      </el-card>
    </div>

    <el-dialog
      v-model="categoryDialogVisible"
      :title="categoryForm.id ? '编辑分类' : '新增分类'"
      width="520px"
      destroy-on-close
    >
      <el-form ref="categoryFormRef" :model="categoryForm" :rules="categoryRules" label-width="90px">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="categoryForm.name" maxlength="50" placeholder="例如：感冒用药" />
        </el-form-item>
        <el-form-item label="分类编码" prop="code">
          <el-input v-model="categoryForm.code" maxlength="50" placeholder="例如：COLD_MEDICINE" />
        </el-form-item>
        <el-form-item label="父分类">
          <el-select v-model="categoryForm.parentId" class="full-width">
            <el-option label="根分类" :value="0" />
            <el-option
              v-for="category in parentCategoryOptions"
              :key="category.id"
              :label="category.name"
              :value="category.id"
            />
          </el-select>
          <div class="field-help">用于建立“感冒用药 → 儿童感冒药”这类二级分类；没有上级时选择根分类。</div>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="categoryForm.description" type="textarea" :rows="3" maxlength="255" />
        </el-form-item>
        <el-form-item label="显示排序">
          <div>
            <el-input-number v-model="categoryForm.sort" :min="0" :max="9999" />
            <div class="field-help">数值越小，在分类列表中越靠前。</div>
          </div>
        </el-form-item>
        <el-form-item label="分类状态">
          <div>
            <el-switch
              v-model="categoryForm.status"
              :active-value="1"
              :inactive-value="0"
              active-text="启用"
              inactive-text="停用"
            />
            <div class="field-help">停用后不在用户端展示，已有药品关联仍会保留。</div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="categoryDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveCategory">保存分类</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="spuDialogVisible"
      :title="spuForm.id ? '编辑药品 SPU' : '新增药品 SPU'"
      width="820px"
      destroy-on-close
      top="5vh"
      @closed="clearSpuImage"
    >
      <el-form ref="spuFormRef" :model="spuForm" :rules="spuRules" label-position="top">
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="SPU 编码（唯一）" prop="spuCode">
              <el-input v-model="spuForm.spuCode" maxlength="50" placeholder="例如：DRUG-000001" />
              <div class="field-help">同一种药的不同包装规格共用此编码，不能与其他药品重复。</div>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="药品通用名" prop="genericName">
              <el-input v-model="spuForm.genericName" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="商品名">
              <el-input v-model="spuForm.tradeName" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="品牌名称">
              <el-input v-model="spuForm.brandName" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="批准文号" prop="approvalNumber">
              <el-input v-model="spuForm.approvalNumber" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="生产企业" prop="manufacturer">
              <el-input v-model="spuForm.manufacturer" maxlength="200" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="OTC 类型" prop="otcType">
              <el-select v-model="spuForm.otcType" class="full-width">
                <el-option label="OTC 甲类" value="OTC_A" />
                <el-option label="OTC 乙类" value="OTC_B" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="剂型" prop="dosageForm">
              <el-select v-model="spuForm.dosageForm" class="full-width" placeholder="请选择剂型">
                <el-option label="片剂" value="片剂" />
                <el-option label="胶囊" value="胶囊" />
                <el-option label="颗粒" value="颗粒" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="状态">
              <el-select v-model="spuForm.status" class="full-width">
                <el-option label="草稿" value="DRAFT" />
                <el-option label="在售" value="ON_SALE" />
                <el-option label="下架" value="OFF_SALE" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="药品分类" prop="categoryIds">
              <el-select
                v-model="spuForm.categoryIds"
                class="full-width"
                multiple
                filterable
                collapse-tags
                collapse-tags-tooltip
                placeholder="请至少选择一个分类"
              >
                <el-option
                  v-for="category in categoryOptions"
                  :key="category.id"
                  :label="categoryOptionLabel(category)"
                  :value="category.id"
                />
              </el-select>
              <div class="field-help">支持选择多个分类；后续也可在药品管理抽屉中调整分类归属。</div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="主要成分" prop="ingredientsText">
              <el-input
                v-model="spuForm.ingredientsText"
                type="textarea"
                :rows="3"
                placeholder="每行一个成分，可使用“成分 | 含量”，例如：对乙酰氨基酚 | 0.5g"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="适应症">
              <el-input v-model="spuForm.indications" type="textarea" :rows="3" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="禁忌">
              <el-input v-model="spuForm.contraindications" type="textarea" :rows="3" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="用法用量">
              <el-input v-model="spuForm.dosage" type="textarea" :rows="3" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="注意事项">
              <el-input v-model="spuForm.precautions" type="textarea" :rows="3" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="不良反应">
              <el-input v-model="spuForm.adverseReactions" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="药物相互作用">
              <el-input v-model="spuForm.interactions" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="特殊人群说明">
              <el-input v-model="spuForm.specialPopulations" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="储存条件">
              <el-input v-model="spuForm.storageCondition" maxlength="255" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="搜索关键词">
              <el-input v-model="spuForm.searchKeywords" maxlength="500" placeholder="多个关键词可用空格分隔" />
            </el-form-item>
          </el-col>
          <el-col v-if="!spuForm.id" :span="24">
            <el-form-item label="药品主图（可选）">
              <div class="spu-image-field">
                <el-upload
                  class="spu-image-uploader"
                  drag
                  action="#"
                  accept="image/jpeg,image/png,image/webp"
                  :auto-upload="false"
                  :show-file-list="false"
                  :on-change="handleSpuImageChange"
                >
                  <img v-if="spuImagePreview" :src="spuImagePreview" alt="药品主图预览" />
                  <div v-else class="upload-placeholder">
                    <span>点击或拖入药品主图</span>
                    <small>支持 JPG、PNG、WebP，大小不超过 5 MB</small>
                  </div>
                </el-upload>
                <div v-if="spuImageFile" class="selected-image-info">
                  <span>{{ spuImageFile.name }}</span>
                  <el-button link type="danger" @click="clearSpuImage">移除</el-button>
                </div>
                <div class="field-help">创建药品后将自动上传并登记为 SPU 主图，其他图片可稍后继续添加。</div>
              </div>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="spuDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveSpu">
          {{ spuForm.id ? '保存修改' : '创建并配置规格' }}
        </el-button>
      </template>
    </el-dialog>

    <el-drawer
      v-model="manageDrawerVisible"
      :title="selectedSpu ? `${selectedSpu.genericName} · 商品配置` : '商品配置'"
      size="68%"
      destroy-on-close
    >
      <template v-if="selectedSpu">
        <div class="drawer-summary">
          <div>
            <el-tag :type="selectedSpu.otcType === 'OTC_A' ? 'warning' : 'success'">
              {{ selectedSpu.otcType }}
            </el-tag>
            <strong>{{ selectedSpu.tradeName || selectedSpu.genericName }}</strong>
            <span>{{ selectedSpu.manufacturer }}</span>
          </div>
          <el-button @click="openSpuDialog(selectedSpu)">编辑主信息</el-button>
        </div>

        <el-tabs v-model="manageTab" class="manage-tabs">
          <el-tab-pane label="规格与库存" name="skus">
            <div class="tab-toolbar">
              <div>
                <strong>SKU 规格</strong>
                <span>大盒、小盒等包装分别维护价格和汇总库存</span>
              </div>
              <el-button type="primary" @click="openSkuDialog()">新增规格</el-button>
            </div>
            <el-table :data="selectedSkus" border>
              <el-table-column prop="skuCode" label="SKU 编码" min-width="150" />
              <el-table-column prop="specification" label="规格" min-width="150" />
              <el-table-column prop="packageUnit" label="单位" width="70" />
              <el-table-column label="售价" width="100">
                <template #default="scope">¥{{ money(scope.row.salePrice) }}</template>
              </el-table-column>
              <el-table-column label="库存" width="130">
                <template #default="scope">
                  {{ scope.row.stockQuantity }} / 锁定 {{ scope.row.lockedQuantity }}
                </template>
              </el-table-column>
              <el-table-column label="预警" width="80">
                <template #default="scope">
                  <el-tag :type="isWarningSku(scope.row) ? 'danger' : 'success'" size="small">
                    {{ scope.row.warningThreshold }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="82">
                <template #default="scope">
                  <el-tag :type="scope.row.status === 1 ? 'success' : 'info'" size="small">
                    {{ scope.row.status === 1 ? '上架' : '下架' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="130" fixed="right">
                <template #default="scope">
                  <el-button link @click="openSkuDialog(scope.row)">编辑</el-button>
                  <el-button link type="danger" @click="deleteSku(scope.row)">删除</el-button>
                </template>
              </el-table-column>
              <template #empty>
                <el-empty :image-size="70" description="还没有规格">
                  <el-button type="primary" @click="openSkuDialog()">新增第一个 SKU</el-button>
                </el-empty>
              </template>
            </el-table>
          </el-tab-pane>

          <el-tab-pane label="分类归属" name="categories">
            <div class="relation-editor">
              <div>
                <h3>选择药品分类</h3>
                <p>一个 SPU 可以同时出现在多个分类中，例如“感冒用药”和“止痛退热”。</p>
              </div>
              <el-select
                v-model="relationCategoryIds"
                multiple
                filterable
                class="relation-select"
                placeholder="选择一个或多个分类"
              >
                <el-option
                  v-for="category in categoryOptions"
                  :key="category.id"
                  :label="categoryOptionLabel(category)"
                  :value="category.id"
                />
              </el-select>
              <div class="field-help relation-help">
                下拉框展示全部父子分类；停用分类会保留现有归属，并以“停用”标记区分。
              </div>
              <el-button type="primary" :loading="saving" @click="saveRelations">保存分类归属</el-button>
            </div>
          </el-tab-pane>

          <el-tab-pane label="商品图片" name="images">
            <div class="tab-toolbar">
              <div>
                <strong>SPU / SKU 图片</strong>
                <span>图片二进制直接保存在 MySQL，列表接口只返回元数据</span>
              </div>
              <el-button type="primary" @click="openImageDialog()">新增图片</el-button>
            </div>
            <el-table :data="selectedImages" border>
              <el-table-column label="预览" width="86">
                <template #default="scope">
                  <el-image
                    class="image-preview"
                    :src="scope.row.contentUrl"
                    :preview-src-list="[scope.row.contentUrl]"
                    preview-teleported
                    fit="cover"
                  >
                    <template #error><div class="image-error">无预览</div></template>
                  </el-image>
                </template>
              </el-table-column>
              <el-table-column prop="originalName" label="文件名" min-width="190" show-overflow-tooltip />
              <el-table-column label="大小" width="90">
                <template #default="scope">{{ formatFileSize(scope.row.fileSize) }}</template>
              </el-table-column>
              <el-table-column label="归属规格" min-width="150">
                <template #default="scope">{{ imageSkuLabel(scope.row.skuId) }}</template>
              </el-table-column>
              <el-table-column label="类型" width="110">
                <template #default="scope"><el-tag size="small">{{ scope.row.imageType }}</el-tag></template>
              </el-table-column>
              <el-table-column prop="sort" label="排序" width="75" />
              <el-table-column label="操作" width="130" fixed="right">
                <template #default="scope">
                  <el-button link @click="openImageDialog(scope.row)">编辑</el-button>
                  <el-button link type="danger" @click="deleteImage(scope.row)">删除</el-button>
                </template>
              </el-table-column>
              <template #empty><el-empty :image-size="70" description="还没有商品图片" /></template>
            </el-table>
          </el-tab-pane>

          <el-tab-pane label="说明书摘要" name="instruction">
            <el-descriptions :column="1" border class="instruction-box">
              <el-descriptions-item label="主要成分">
                {{ ingredientSummary(selectedSpu.activeIngredients) }}
              </el-descriptions-item>
              <el-descriptions-item label="适应症">{{ selectedSpu.indications || '未填写' }}</el-descriptions-item>
              <el-descriptions-item label="禁忌">{{ selectedSpu.contraindications || '未填写' }}</el-descriptions-item>
              <el-descriptions-item label="用法用量">{{ selectedSpu.dosage || '未填写' }}</el-descriptions-item>
              <el-descriptions-item label="注意事项">{{ selectedSpu.precautions || '未填写' }}</el-descriptions-item>
              <el-descriptions-item label="特殊人群">{{ selectedSpu.specialPopulations || '未填写' }}</el-descriptions-item>
            </el-descriptions>
          </el-tab-pane>
        </el-tabs>
      </template>
    </el-drawer>

    <el-dialog
      v-model="skuDialogVisible"
      :title="skuForm.id ? '编辑 SKU 规格' : '新增 SKU 规格'"
      width="650px"
      destroy-on-close
    >
      <el-form ref="skuFormRef" :model="skuForm" :rules="skuRules" label-width="105px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="SKU 编码" prop="skuCode">
              <el-input v-model="skuForm.skuCode" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="商品条码">
              <el-input v-model="skuForm.barcode" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="16">
            <el-form-item label="规格" prop="specification">
              <el-input v-model="skuForm.specification" maxlength="200" placeholder="例如：0.5g×10片" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="包装单位" prop="packageUnit">
              <el-input v-model="skuForm.packageUnit" maxlength="20" placeholder="盒" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="销售价" prop="salePrice">
              <el-input-number v-model="skuForm.salePrice" :min="0" :precision="2" :step="1" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="市场价">
              <el-input-number v-model="skuForm.marketPrice" :min="0" :precision="2" :step="1" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="总库存">
              <el-input-number v-model="skuForm.stockQuantity" :min="0" :max="999999" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="锁定库存">
              <el-input-number
                v-model="skuForm.lockedQuantity"
                :min="0"
                :max="skuForm.stockQuantity"
                class="full-width"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="预警阈值">
              <el-input-number v-model="skuForm.warningThreshold" :min="0" :max="999999" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="最小购买数">
              <el-input-number v-model="skuForm.minPurchaseQuantity" :min="1" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="最大购买数">
              <el-input-number
                v-model="skuForm.maxPurchaseQuantity"
                :min="skuForm.minPurchaseQuantity"
                class="full-width"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="上架状态">
              <el-switch v-model="skuForm.status" :active-value="1" :inactive-value="0" active-text="上架" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="skuDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveSku">保存规格</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="imageDialogVisible"
      :title="imageForm.id ? '编辑商品图片' : '新增商品图片'"
      width="600px"
      destroy-on-close
      @closed="clearImageFile"
    >
      <el-form ref="imageFormRef" :model="imageForm" :rules="imageRules" label-width="95px">
        <el-form-item label="图片文件" :required="!imageForm.id">
          <div class="spu-image-field">
            <el-upload
              class="spu-image-uploader compact-image-uploader"
              drag
              action="#"
              accept="image/jpeg,image/png,image/webp"
              :auto-upload="false"
              :show-file-list="false"
              :on-change="handleImageFileChange"
            >
              <img v-if="imageFilePreview" :src="imageFilePreview" alt="商品图片预览" />
              <div v-else class="upload-placeholder compact-upload-placeholder">
                <span>{{ imageForm.id ? '点击选择新文件可替换当前图片' : '点击或拖入商品图片' }}</span>
                <small>图片将以二进制保存到数据库，最大 5 MB</small>
              </div>
            </el-upload>
            <div v-if="imageBinaryFile" class="selected-image-info">
              <span>{{ imageBinaryFile.name }}</span>
              <el-button link type="danger" @click="clearImageFile">移除</el-button>
            </div>
          </div>
        </el-form-item>
        <el-form-item label="归属规格">
          <el-select v-model="imageForm.skuId" clearable class="full-width" placeholder="不选择表示 SPU 公共图片">
            <el-option label="SPU 公共图片" :value="null" />
            <el-option
              v-for="sku in selectedSkus"
              :key="sku.id"
              :label="`${sku.specification}（${sku.skuCode}）`"
              :value="sku.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="图片类型" prop="imageType">
          <el-select v-model="imageForm.imageType" class="full-width">
            <el-option label="主图" value="MAIN" />
            <el-option label="详情图" value="DETAIL" />
            <el-option label="包装图" value="PACKAGE" />
            <el-option label="说明书图" value="INSTRUCTION" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="imageForm.sort" :min="0" :max="9999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="imageDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveImage">保存图片</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import { drugApi } from '@/api/drug'

const loading = ref(false)
const saving = ref(false)
const categories = ref([])
const spus = ref([])
const skus = ref([])
const relations = ref([])
const images = ref([])
const categorySpus = ref([])

const categoryKeyword = ref('')
const expandedCategoryIds = ref(new Set())
const spuKeyword = ref('')
const spuStatusFilter = ref('')
const selectedCategoryId = ref(null)
const catalogLoading = ref(false)

const categoryDialogVisible = ref(false)
const spuDialogVisible = ref(false)
const skuDialogVisible = ref(false)
const imageDialogVisible = ref(false)
const manageDrawerVisible = ref(false)
const manageTab = ref('skus')
const selectedSpuId = ref(null)
const relationCategoryIds = ref([])
const spuImageFile = ref(null)
const spuImagePreview = ref('')
const imageBinaryFile = ref(null)
const imageFilePreview = ref('')

const categoryFormRef = ref()
const spuFormRef = ref()
const skuFormRef = ref()
const imageFormRef = ref()

const emptyCategoryForm = () => ({
  id: null,
  parentId: 0,
  name: '',
  code: '',
  iconUrl: '',
  description: '',
  sort: 0,
  status: 1
})

const emptySpuForm = () => ({
  id: null,
  categoryIds: [],
  spuCode: '',
  genericName: '',
  tradeName: '',
  brandName: '',
  approvalNumber: '',
  manufacturer: '',
  otcType: 'OTC_B',
  dosageForm: '',
  ingredientsText: '',
  indications: '',
  contraindications: '',
  dosage: '',
  adverseReactions: '',
  interactions: '',
  precautions: '',
  specialPopulations: '',
  instructionFullText: '',
  storageCondition: '',
  searchKeywords: '',
  status: 'DRAFT',
  sort: 0,
  salesCount: 0,
  version: 0
})

const emptySkuForm = () => ({
  id: null,
  spuId: null,
  skuCode: '',
  barcode: '',
  specification: '',
  packageUnit: '盒',
  salePrice: 0,
  marketPrice: null,
  stockQuantity: 0,
  lockedQuantity: 0,
  warningThreshold: 10,
  minPurchaseQuantity: 1,
  maxPurchaseQuantity: 99,
  status: 0,
  sort: 0,
  salesCount: 0,
  version: 0
})

const emptyImageForm = () => ({
  id: null,
  spuId: null,
  skuId: null,
  imageType: 'MAIN',
  sort: 0
})

const categoryForm = reactive(emptyCategoryForm())
const spuForm = reactive(emptySpuForm())
const skuForm = reactive(emptySkuForm())
const imageForm = reactive(emptyImageForm())

const categoryRules = {
  name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }],
  code: [{ required: true, message: '请输入分类编码', trigger: 'blur' }]
}

const spuRules = {
  categoryIds: [{ required: true, type: 'array', min: 1, message: '请至少选择一个药品分类', trigger: 'change' }],
  spuCode: [{ required: true, message: '请输入 SPU 编码', trigger: 'blur' }],
  genericName: [{ required: true, message: '请输入药品通用名', trigger: 'blur' }],
  approvalNumber: [{ required: true, message: '请输入批准文号', trigger: 'blur' }],
  manufacturer: [{ required: true, message: '请输入生产企业', trigger: 'blur' }],
  otcType: [{ required: true, message: '请选择 OTC 类型', trigger: 'change' }],
  dosageForm: [{ required: true, message: '请选择剂型', trigger: 'change' }],
  ingredientsText: [{ required: true, message: '请至少填写一个主要成分', trigger: 'blur' }]
}

const skuRules = {
  skuCode: [{ required: true, message: '请输入 SKU 编码', trigger: 'blur' }],
  specification: [{ required: true, message: '请输入规格', trigger: 'blur' }],
  packageUnit: [{ required: true, message: '请输入包装单位', trigger: 'blur' }],
  salePrice: [{ required: true, message: '请输入销售价', trigger: 'change' }]
}

const imageRules = {
  imageType: [{ required: true, message: '请选择图片类型', trigger: 'change' }]
}

const activeCategories = computed(() => categories.value.filter(item => item.status === 1))
const activeCategoryCount = computed(() => activeCategories.value.length)
const warningSkuCount = computed(() => skus.value.filter(isWarningSku).length)
const selectedSpu = computed(() => spus.value.find(item => item.id === selectedSpuId.value))
const selectedSkus = computed(() => spuSkus(selectedSpuId.value))
const selectedImages = computed(() => images.value.filter(item => item.spuId === selectedSpuId.value))
const selectedCategory = computed(() => categories.value.find(item => item.id === selectedCategoryId.value))
const selectedCategoryHasChildren = computed(() => categories.value
  .some(item => item.parentId === selectedCategoryId.value))
const catalogSpus = computed(() => selectedCategoryId.value === null ? spus.value : categorySpus.value)
const coverUrlBySpuId = computed(() => {
  const covers = new Map()
  const imagePriority = image => {
    const isMain = image.imageType === 'MAIN'
    if (!image.skuId && isMain) return 0
    if (!image.skuId) return 1
    return isMain ? 2 : 3
  }
  const sortedImages = [...images.value].sort((a, b) =>
    imagePriority(a) - imagePriority(b) || a.sort - b.sort || a.id - b.id)
  sortedImages.forEach(image => {
    if (!covers.has(image.spuId)) covers.set(image.spuId, image.contentUrl)
  })
  return covers
})

const visibleCategoryRows = computed(() => {
  const keyword = categoryKeyword.value.trim().toLowerCase()
  const sortedCategories = [...categories.value].sort((a, b) => a.sort - b.sort || a.id - b.id)
  const categoryById = new Map(sortedCategories.map(category => [category.id, category]))
  const childrenByParentId = new Map()
  sortedCategories.forEach(category => {
    const children = childrenByParentId.get(category.parentId) || []
    children.push(category)
    childrenByParentId.set(category.parentId, children)
  })

  const visibleIds = new Set()
  if (keyword) {
    sortedCategories.forEach(category => {
      if (!`${category.name} ${category.code}`.toLowerCase().includes(keyword)) return
      let current = category
      while (current && !visibleIds.has(current.id)) {
        visibleIds.add(current.id)
        current = categoryById.get(current.parentId)
      }
    })
  }

  const rows = []
  const visitedIds = new Set()
  const appendCategory = (category, depth) => {
    if (visitedIds.has(category.id) || (keyword && !visibleIds.has(category.id))) return
    visitedIds.add(category.id)
    const children = childrenByParentId.get(category.id) || []
    rows.push({ category, depth, hasChildren: children.length > 0 })
    if (keyword || expandedCategoryIds.value.has(category.id)) {
      children.forEach(child => appendCategory(child, depth + 1))
    }
  }
  const rootCategories = sortedCategories.filter(category =>
    !category.parentId || !categoryById.has(category.parentId))
  rootCategories.forEach(category => appendCategory(category, 0))
  return rows
})

const filteredSpus = computed(() => {
  const keyword = spuKeyword.value.trim().toLowerCase()
  return [...catalogSpus.value]
    .filter(item => {
      const text = `${item.genericName} ${item.tradeName || ''} ${item.brandName || ''} ${item.spuCode}`.toLowerCase()
      return (!keyword || text.includes(keyword)) && (!spuStatusFilter.value || item.status === spuStatusFilter.value)
    })
    .sort((a, b) => a.sort - b.sort || b.id - a.id)
})

const parentCategoryOptions = computed(() => {
  const excludedIds = categoryForm.id ? descendantCategoryIds(categoryForm.id) : new Set()
  return categories.value.filter(item => !excludedIds.has(item.id))
})
const categoryOptions = computed(() => [...categories.value]
  .sort((a, b) => a.sort - b.sort || a.id - b.id))

async function loadAll() {
  loading.value = true
  try {
    const [categoryData, spuData, skuData, relationData, imageData] = await Promise.all([
      drugApi.listAll('categories'),
      drugApi.listAll('spus'),
      drugApi.listAll('skus'),
      drugApi.listAll('relations'),
      drugApi.listAll('images')
    ])
    categories.value = categoryData
    spus.value = spuData
    skus.value = skuData
    relations.value = relationData
    images.value = imageData
    if (selectedCategoryId.value !== null) {
      const categoryExists = categories.value.some(item => item.id === selectedCategoryId.value)
      if (categoryExists) {
        categorySpus.value = await drugApi.listSpusByCategory(selectedCategoryId.value)
      } else {
        selectedCategoryId.value = null
        categorySpus.value = []
      }
    }
    syncRelationSelection()
  } catch (error) {
    showError(error)
  } finally {
    loading.value = false
  }
}

async function selectCategory(category) {
  const categoryId = category?.id ?? null
  if (selectedCategoryId.value === categoryId) return
  if (categoryId === null) {
    selectedCategoryId.value = null
    categorySpus.value = []
    return
  }

  catalogLoading.value = true
  try {
    const records = await drugApi.listSpusByCategory(categoryId)
    selectedCategoryId.value = categoryId
    categorySpus.value = records
  } catch (error) {
    showError(error)
  } finally {
    catalogLoading.value = false
  }
}

async function selectCategoryRow(row) {
  if (row.hasChildren) toggleCategory(row.category.id)
  await selectCategory(row.category)
}

function toggleCategory(categoryId) {
  const nextIds = new Set(expandedCategoryIds.value)
  if (nextIds.has(categoryId)) {
    nextIds.delete(categoryId)
  } else {
    nextIds.add(categoryId)
  }
  expandedCategoryIds.value = nextIds
}

function isCategoryExpanded(categoryId) {
  return Boolean(categoryKeyword.value.trim()) || expandedCategoryIds.value.has(categoryId)
}

function openCategoryDialog(category) {
  Object.assign(categoryForm, emptyCategoryForm(), category || {})
  categoryDialogVisible.value = true
}

async function saveCategory() {
  if (!(await validate(categoryFormRef))) return
  await withSaving(async () => {
    const payload = { ...categoryForm }
    delete payload.id
    if (categoryForm.id) {
      await drugApi.update('categories', categoryForm.id, payload)
    } else {
      await drugApi.create('categories', payload)
    }
    categoryDialogVisible.value = false
    await loadAll()
    ElMessage.success('分类已保存')
  })
}

async function deleteCategory(category) {
  if (relations.value.some(item => item.categoryId === category.id)) {
    ElMessage.warning('该分类仍有关联药品，请先解除分类归属')
    return
  }
  if (categories.value.some(item => item.parentId === category.id)) {
    ElMessage.warning('该分类仍有子分类，不能直接删除')
    return
  }
  if (!(await confirmDelete(`确定删除分类“${category.name}”吗？`))) return
  await withSaving(async () => {
    await drugApi.remove('categories', category.id)
    if (selectedCategoryId.value === category.id) {
      selectedCategoryId.value = null
      categorySpus.value = []
    }
    await loadAll()
    ElMessage.success('分类已删除')
  })
}

function openSpuDialog(spu) {
  clearSpuImage()
  Object.assign(spuForm, emptySpuForm(), spu || {})
  spuForm.categoryIds = spu
    ? relations.value.filter(item => item.spuId === spu.id).map(item => item.categoryId)
    : (selectedCategoryId.value === null ? [] : [selectedCategoryId.value])
  spuForm.ingredientsText = ingredientsToText(spu?.activeIngredients)
  spuDialogVisible.value = true
}

async function saveSpu() {
  if (!(await validate(spuFormRef))) return
  await withSaving(async () => {
    const creating = !spuForm.id
    const payload = { ...spuForm, activeIngredients: parseIngredients(spuForm.ingredientsText) }
    delete payload.id
    delete payload.ingredientsText
    let saved
    if (spuForm.id) {
      saved = await drugApi.update('spus', spuForm.id, payload)
    } else {
      saved = await drugApi.create('spus', payload)
    }

    let imageSaved = false
    if (creating && spuImageFile.value) {
      try {
        await drugApi.uploadImage(spuImageFile.value, {
          spuId: saved.data.id,
          skuId: null,
          imageType: 'MAIN',
          sort: 0
        })
        imageSaved = true
      } catch (error) {
        ElMessage.warning(`药品已创建，但主图保存失败：${error.message || '请稍后在商品图片中补充'}`)
      }
    }

    spuDialogVisible.value = false
    clearSpuImage()
    await loadAll()
    ElMessage.success(imageSaved ? '药品主信息和主图已保存' : '药品主信息已保存')
    if (creating) {
      const created = saved.data
      openManage(created)
    }
  })
}

function categoryOptionLabel(category) {
  const parent = categories.value.find(item => item.id === category.parentId)
  const path = parent ? `${parent.name} / ${category.name}` : category.name
  return category.status === 1 ? path : `${path}（停用）`
}

function handleSpuImageChange(uploadFile) {
  const file = uploadFile.raw
  if (!validateImageFile(file)) {
    clearSpuImage()
    return
  }
  releaseSpuImagePreview()
  spuImageFile.value = file
  spuImagePreview.value = URL.createObjectURL(file)
}

function validateImageFile(file) {
  if (!file) return false
  const allowedTypes = ['image/jpeg', 'image/png', 'image/webp']
  if (!allowedTypes.includes(file.type)) {
    ElMessage.warning('仅支持 JPG、PNG、WebP 图片')
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 5 MB')
    return false
  }
  return true
}

function releaseSpuImagePreview() {
  if (spuImagePreview.value.startsWith('blob:')) {
    URL.revokeObjectURL(spuImagePreview.value)
  }
}

function clearSpuImage() {
  releaseSpuImagePreview()
  spuImageFile.value = null
  spuImagePreview.value = ''
}

async function deleteSpu(spu) {
  const hasChildren = spuSkus(spu.id).length ||
    relations.value.some(item => item.spuId === spu.id) ||
    images.value.some(item => item.spuId === spu.id)
  if (hasChildren) {
    ElMessage.warning('该药品仍有 SKU、分类关联或图片，请先清理关联数据')
    return
  }
  if (!(await confirmDelete(`确定删除药品“${spu.genericName}”吗？`))) return
  await withSaving(async () => {
    await drugApi.remove('spus', spu.id)
    await loadAll()
    ElMessage.success('药品已删除')
  })
}

function openManage(spu, tab = 'skus') {
  selectedSpuId.value = spu.id
  manageTab.value = tab
  syncRelationSelection()
  manageDrawerVisible.value = true
}

function openSkuDialog(sku) {
  Object.assign(skuForm, emptySkuForm(), sku || {}, { spuId: selectedSpuId.value })
  skuDialogVisible.value = true
}

async function saveSku() {
  if (!(await validate(skuFormRef))) return
  if (skuForm.lockedQuantity > skuForm.stockQuantity) {
    ElMessage.warning('锁定库存不能大于总库存')
    return
  }
  if (skuForm.maxPurchaseQuantity < skuForm.minPurchaseQuantity) {
    ElMessage.warning('最大购买数不能小于最小购买数')
    return
  }
  await withSaving(async () => {
    const payload = { ...skuForm }
    delete payload.id
    if (!payload.barcode) payload.barcode = null
    if (skuForm.id) {
      await drugApi.update('skus', skuForm.id, payload)
    } else {
      await drugApi.create('skus', payload)
    }
    skuDialogVisible.value = false
    await loadAll()
    ElMessage.success('SKU 规格已保存')
  })
}

async function deleteSku(sku) {
  if (images.value.some(item => item.skuId === sku.id)) {
    ElMessage.warning('该 SKU 仍有规格图片，请先删除或调整图片归属')
    return
  }
  if (!(await confirmDelete(`确定删除规格“${sku.specification}”吗？`))) return
  await withSaving(async () => {
    await drugApi.remove('skus', sku.id)
    await loadAll()
    ElMessage.success('SKU 已删除')
  })
}

async function saveRelations() {
  await withSaving(async () => {
    const current = relations.value.filter(item => item.spuId === selectedSpuId.value)
    const targetIds = new Set(relationCategoryIds.value)
    const currentIds = new Set(current.map(item => item.categoryId))
    const toDelete = current.filter(item => !targetIds.has(item.categoryId))
    const toCreate = relationCategoryIds.value.filter(categoryId => !currentIds.has(categoryId))
    await Promise.all([
      ...toDelete.map(item => drugApi.remove('relations', item.id)),
      ...toCreate.map(categoryId => drugApi.create('relations', {
        spuId: selectedSpuId.value,
        categoryId
      }))
    ])
    await loadAll()
    ElMessage.success('分类归属已保存')
  })
}

function openImageDialog(image) {
  clearImageFile()
  Object.assign(imageForm, emptyImageForm(), image || {}, { spuId: selectedSpuId.value })
  if (image?.contentUrl) imageFilePreview.value = image.contentUrl
  imageDialogVisible.value = true
}

async function saveImage() {
  if (!(await validate(imageFormRef))) return
  if (!imageForm.id && !imageBinaryFile.value) {
    ElMessage.warning('请选择需要上传的图片')
    return
  }
  await withSaving(async () => {
    const payload = {
      spuId: imageForm.spuId,
      skuId: imageForm.skuId,
      imageType: imageForm.imageType,
      sort: imageForm.sort
    }
    if (imageForm.id) {
      await drugApi.update('images', imageForm.id, payload)
      if (imageBinaryFile.value) {
        await drugApi.replaceImage(imageForm.id, imageBinaryFile.value)
      }
    } else {
      await drugApi.uploadImage(imageBinaryFile.value, payload)
    }
    imageDialogVisible.value = false
    clearImageFile()
    await loadAll()
    ElMessage.success('图片信息已保存')
  })
}

function handleImageFileChange(uploadFile) {
  const file = uploadFile.raw
  if (!validateImageFile(file)) {
    clearImageFile()
    return
  }
  releaseImageFilePreview()
  imageBinaryFile.value = file
  imageFilePreview.value = URL.createObjectURL(file)
}

function releaseImageFilePreview() {
  if (imageFilePreview.value.startsWith('blob:')) {
    URL.revokeObjectURL(imageFilePreview.value)
  }
}

function clearImageFile() {
  releaseImageFilePreview()
  imageBinaryFile.value = null
  imageFilePreview.value = ''
}

async function deleteImage(image) {
  if (!(await confirmDelete('确定删除这张商品图片吗？'))) return
  await withSaving(async () => {
    await drugApi.remove('images', image.id)
    await loadAll()
    ElMessage.success('图片已删除')
  })
}

function spuSkus(spuId) {
  return skus.value.filter(item => item.spuId === spuId)
}

function spuCategories(spuId) {
  const categoryIds = relations.value
    .filter(item => item.spuId === spuId)
    .map(item => item.categoryId)
  return categories.value.filter(item => categoryIds.includes(item.id))
}

function drugCoverUrl(spuId) {
  return coverUrlBySpuId.value.get(spuId) || ''
}

function descendantCategoryIds(categoryId) {
  const categoryIds = new Set([categoryId])
  let foundNewCategory
  do {
    foundNewCategory = false
    categories.value.forEach(category => {
      if (categoryIds.has(category.parentId) && !categoryIds.has(category.id)) {
        categoryIds.add(category.id)
        foundNewCategory = true
      }
    })
  } while (foundNewCategory)
  return categoryIds
}

function categoryDrugCount(categoryId) {
  const categoryIds = descendantCategoryIds(categoryId)
  return new Set(relations.value
    .filter(item => categoryIds.has(item.categoryId))
    .map(item => item.spuId)).size
}

function availableStock(spuId) {
  return spuSkus(spuId).reduce(
    (total, sku) => total + Math.max(0, sku.stockQuantity - sku.lockedQuantity),
    0
  )
}

function isWarningSku(sku) {
  return sku.stockQuantity - sku.lockedQuantity <= sku.warningThreshold
}

function syncRelationSelection() {
  if (!selectedSpuId.value) return
  relationCategoryIds.value = relations.value
    .filter(item => item.spuId === selectedSpuId.value)
    .map(item => item.categoryId)
}

function imageSkuLabel(skuId) {
  if (!skuId) return 'SPU 公共图片'
  const sku = skus.value.find(item => item.id === skuId)
  return sku ? sku.specification : `SKU #${skuId}`
}

function ingredientsToText(value) {
  if (!Array.isArray(value)) return ''
  return value
    .map(item => typeof item === 'string' ? item : `${item.name || ''}${item.amount ? ` | ${item.amount}` : ''}`)
    .filter(Boolean)
    .join('\n')
}

function parseIngredients(value) {
  return value
    .split(/\r?\n/)
    .map(line => line.trim())
    .filter(Boolean)
    .map(line => {
      const parts = line.split(/\s*[|｜:：]\s*/, 2)
      return { name: parts[0], amount: parts[1] || '' }
    })
}

function ingredientSummary(value) {
  return ingredientsToText(value).replaceAll('\n', '；') || '未填写'
}

function spuStatusLabel(status) {
  return { DRAFT: '草稿', ON_SALE: '在售', OFF_SALE: '下架' }[status] || status
}

function spuStatusType(status) {
  return { DRAFT: 'info', ON_SALE: 'success', OFF_SALE: 'warning' }[status] || 'info'
}

function formatTime(value) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '--'
}

function formatFileSize(value) {
  const size = Number(value || 0)
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}

function money(value) {
  return Number(value || 0).toFixed(2)
}

async function validate(formRef) {
  try {
    await formRef.value.validate()
    return true
  } catch {
    return false
  }
}

async function withSaving(action) {
  saving.value = true
  try {
    await action()
  } catch (error) {
    showError(error)
  } finally {
    saving.value = false
  }
}

function showError(error) {
  ElMessage.error(error.message || '操作失败，请稍后重试')
}

async function confirmDelete(message) {
  try {
    await ElMessageBox.confirm(message, '删除确认', {
      type: 'warning',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消'
    })
    return true
  } catch {
    return false
  }
}

onMounted(loadAll)
</script>

<style scoped>
.drug-page {
  display: flex;
  flex-direction: column;
  min-width: 980px;
  height: 100%;
  min-height: 0;
}

.page-actions,
.inline-fields,
.tag-list {
  display: flex;
  align-items: center;
  gap: 10px;
}

.integration-alert {
  margin-bottom: 18px;
}

.summary-row {
  margin-bottom: 18px;
}

.summary-card :deep(.el-card__body) {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 20px;
}

.summary-card span {
  color: #7a8793;
}

.summary-card strong {
  color: #17324d;
  font-size: 28px;
}

.warning-card strong {
  color: #d97706;
}

.drug-workspace {
  display: grid;
  flex: 1;
  grid-template-columns: 310px minmax(0, 1fr);
  gap: 18px;
  align-items: stretch;
  min-height: 0;
}

.category-panel,
.spu-panel {
  border: 0;
  height: 100%;
}

.category-panel,
.spu-panel {
  display: flex;
  flex-direction: column;
}

.category-panel :deep(.el-card__body),
.spu-panel :deep(.el-card__body) {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.category-panel :deep(.el-card__body) {
  display: flex;
  flex-direction: column;
}

.card-header,
.tab-toolbar,
.drawer-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.card-header > div:first-child,
.tab-toolbar > div,
.drawer-summary > div {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.card-header small,
.tab-toolbar span,
.drawer-summary span,
.category-item small,
.drug-name-cell small,
.stock-cell span {
  color: #8b97a3;
  font-size: 12px;
}

.panel-search {
  margin-bottom: 12px;
}

.category-scroll-area {
  flex: 1;
  min-height: 0;
  overflow-x: hidden;
  overflow-y: auto;
  scrollbar-gutter: stable;
}

.category-list {
  position: relative;
}

.spu-panel :deep(.el-table) {
  min-height: 0;
}

.category-tree-enter-active,
.category-tree-leave-active {
  max-height: 76px;
  overflow: hidden;
  transition:
    opacity 0.32s ease,
    transform 0.32s ease,
    max-height 0.36s cubic-bezier(0.22, 1, 0.36, 1),
    padding-top 0.36s cubic-bezier(0.22, 1, 0.36, 1),
    padding-bottom 0.36s cubic-bezier(0.22, 1, 0.36, 1);
}

.category-tree-enter-from,
.category-tree-leave-to {
  max-height: 0;
  padding-top: 0;
  padding-bottom: 0;
  opacity: 0;
  transform: translateY(-6px);
}

.category-tree-move {
  transition: transform 0.36s cubic-bezier(0.22, 1, 0.36, 1);
}

.category-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 13px 4px;
  border-bottom: 1px solid #eef1f4;
}

.category-filter-item {
  box-sizing: border-box;
  padding: 13px 12px;
  border-radius: 7px;
  cursor: pointer;
  transition: background-color 0.2s ease, box-shadow 0.2s ease;
}

.category-filter-item:hover {
  background: #f4f9f7;
}

.category-filter-item.is-active {
  background: #ecf8f3;
  box-shadow: inset 3px 0 0 #1f9d73;
}

.category-filter-item.is-active .category-name {
  color: #167454;
}

.category-copy,
.drug-name-cell,
.stock-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.category-main {
  display: flex;
  align-items: center;
  min-width: 0;
}

.tree-toggle,
.tree-toggle-placeholder {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 20px;
  width: 20px;
  height: 20px;
  color: #769087;
  font-size: 14px;
}

.tree-toggle.has-children {
  color: #167454;
  font-size: 22px;
  transition: transform 0.32s ease;
}

.tree-toggle.is-expanded {
  transform: rotate(90deg);
}

.category-copy > div {
  display: flex;
  align-items: center;
  gap: 7px;
}

.category-name {
  max-width: 130px;
  overflow: hidden;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.compact-actions {
  display: flex;
  flex-shrink: 0;
}

.compact-actions :deep(.el-button + .el-button) {
  margin-left: 3px;
}

.spu-card-header {
  align-items: flex-start;
}

.table-filters {
  display: grid;
  grid-template-columns: 230px 120px;
  gap: 10px;
}

.drug-cell {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.drug-cover,
.drug-cover-placeholder {
  flex: 0 0 58px;
  width: 58px;
  height: 58px;
  border: 1px solid #e3e9ed;
  border-radius: 8px;
  overflow: hidden;
  background: #f5f7f8;
}

.drug-cover-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;
  padding: 6px;
  color: #9aa5af;
  font-size: 11px;
  line-height: 1.3;
  text-align: center;
}

.drug-name-cell strong {
  color: #1e3348;
  font-size: 14px;
}

.drug-name-cell span {
  color: #647382;
}

.tag-list {
  flex-wrap: wrap;
  gap: 5px;
}

.more-text,
.muted-text {
  color: #9aa5af;
  font-size: 12px;
}

.full-width,
.relation-select {
  width: 100%;
}

.field-help {
  margin-top: 5px;
  color: #8b97a3;
  font-size: 12px;
  line-height: 1.45;
}

.spu-image-field {
  width: 100%;
}

.spu-image-uploader {
  width: 100%;
}

.spu-image-uploader :deep(.el-upload),
.spu-image-uploader :deep(.el-upload-dragger) {
  width: 100%;
}

.spu-image-uploader :deep(.el-upload-dragger) {
  height: 178px;
  padding: 0;
  overflow: hidden;
}

.spu-image-uploader img {
  display: block;
  width: 100%;
  height: 176px;
  object-fit: contain;
  background: #f7f9fb;
}

.compact-image-uploader :deep(.el-upload-dragger) {
  height: 150px;
}

.compact-image-uploader img,
.upload-placeholder.compact-upload-placeholder {
  height: 148px;
}

.upload-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 176px;
  gap: 8px;
  color: #557188;
}

.upload-placeholder span {
  font-weight: 600;
}

.upload-placeholder small {
  color: #8b97a3;
}

.selected-image-info {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 6px;
  color: #607385;
  font-size: 13px;
}

.selected-image-info span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.drawer-summary {
  padding: 14px 16px;
  background: #f5faf8;
  border: 1px solid #dcefe7;
  border-radius: 8px;
}

.drawer-summary > div {
  flex-direction: row;
  align-items: center;
}

.manage-tabs {
  margin-top: 16px;
}

.tab-toolbar {
  margin-bottom: 16px;
}

.relation-editor {
  max-width: 720px;
  padding: 10px 2px;
}

.relation-editor h3 {
  margin: 0 0 8px;
}

.relation-editor p {
  margin: 0 0 20px;
  color: #7a8793;
}

.relation-select {
  display: block;
  margin-bottom: 0;
}

.relation-help {
  margin-bottom: 18px;
}

.image-preview {
  width: 52px;
  height: 52px;
  border-radius: 6px;
}

.image-error {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  color: #a0a8b0;
  font-size: 11px;
  background: #f1f3f5;
}

.instruction-box {
  margin-top: 8px;
}

@media (max-width: 1280px) {
  .drug-workspace {
    grid-template-columns: 270px minmax(0, 1fr);
  }

  .table-filters {
    grid-template-columns: 180px 110px;
  }
}
</style>
