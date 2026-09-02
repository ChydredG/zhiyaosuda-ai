import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import { drugApi } from '@/api/drug'

export default {
  name: "DrugListView",
  setup() {
    const CATEGORY_TRANSITION_MS = 420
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
    const imageFilePreviewOwned = ref(false)
    const loadedImageObjectUrls = new Set()
    let categoryRequestSequence = 0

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
      ingredientRows: [emptyIngredientRow()],
      indications: '',
      contraindications: '',
      dosage: '',
      adverseReactions: '',
      interactions: '',
      precautions: '',
      specialPopulations: '',
      instructionFullText: '',
      storageCondition: '',
      keywordRows: [emptyKeywordRow()],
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
      dosageForm: [{ required: true, message: '请选择剂型', trigger: 'change' }]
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
    const skusBySpuId = computed(() => {
      const result = new Map()
      skus.value.forEach(sku => {
        const records = result.get(sku.spuId) || []
        records.push(sku)
        result.set(sku.spuId, records)
      })
      return result
    })
    const categoriesBySpuId = computed(() => {
      const result = new Map()
      const categoryById = new Map(categories.value.map(category => [category.id, category]))
      relations.value.forEach(relation => {
        const category = categoryById.get(relation.categoryId)
        if (!category) return
        const records = result.get(relation.spuId) || []
        records.push(category)
        result.set(relation.spuId, records)
      })
      return result
    })
    const availableStockBySpuId = computed(() => {
      const result = new Map()
      skus.value.forEach(sku => {
        const available = Math.max(0, Number(sku.stockQuantity || 0) - Number(sku.lockedQuantity || 0))
        result.set(sku.spuId, (result.get(sku.spuId) || 0) + available)
      })
      return result
    })
    const categoryDrugCountById = computed(() => {
      const childrenByParentId = new Map()
      const directSpuIdsByCategory = new Map()
      categories.value.forEach(category => {
        const children = childrenByParentId.get(category.parentId) || []
        children.push(category.id)
        childrenByParentId.set(category.parentId, children)
        directSpuIdsByCategory.set(category.id, new Set())
      })
      relations.value.forEach(relation => {
        const spuIds = directSpuIdsByCategory.get(relation.categoryId)
        if (spuIds) spuIds.add(relation.spuId)
      })

      const descendantSpuIdsByCategory = new Map()
      const visitingIds = new Set()
      const collectSpuIds = categoryId => {
        if (descendantSpuIdsByCategory.has(categoryId)) {
          return descendantSpuIdsByCategory.get(categoryId)
        }
        const result = new Set(directSpuIdsByCategory.get(categoryId) || [])
        if (visitingIds.has(categoryId)) return result
        visitingIds.add(categoryId)
        const childIds = childrenByParentId.get(categoryId) || []
        childIds.forEach(childId => {
          collectSpuIds(childId).forEach(spuId => result.add(spuId))
        })
        visitingIds.delete(categoryId)
        descendantSpuIdsByCategory.set(categoryId, result)
        return result
      }

      const result = new Map()
      categories.value.forEach(category => result.set(category.id, collectSpuIds(category.id).size))
      return result
    })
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
        if (image.previewUrl && !covers.has(image.spuId)) covers.set(image.spuId, image.previewUrl)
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
          const ingredientNames = normalizeIngredients(item.activeIngredients).map(ingredient => ingredient.name).join(' ')
          const text = `${item.genericName} ${item.tradeName || ''} ${item.brandName || ''} ${item.spuCode} ${item.searchKeywords || ''} ${ingredientNames}`.toLowerCase()
          return matchesKeyword(text, keyword) && (!spuStatusFilter.value || item.status === spuStatusFilter.value)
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
        images.value = await loadImagePreviews(imageData)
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

    async function selectCategory(category, minimumDelay = 0) {
      const categoryId = category?.id ?? null
      if (selectedCategoryId.value === categoryId) return
      const requestSequence = ++categoryRequestSequence
      if (categoryId === null) {
        selectedCategoryId.value = null
        categorySpus.value = []
        catalogLoading.value = false
        return
      }

      const requestStartedAt = Date.now()
      catalogLoading.value = true
      try {
        const records = await drugApi.listSpusByCategory(categoryId)
        const remainingDelay = minimumDelay - (Date.now() - requestStartedAt)
        if (remainingDelay > 0) await wait(remainingDelay)
        if (requestSequence !== categoryRequestSequence) return
        selectedCategoryId.value = categoryId
        categorySpus.value = records
      } catch (error) {
        if (requestSequence === categoryRequestSequence) showError(error)
      } finally {
        if (requestSequence === categoryRequestSequence) catalogLoading.value = false
      }
    }

    async function selectCategoryRow(row) {
      if (row.hasChildren) toggleCategory(row.category.id)
      await selectCategory(row.category, row.hasChildren ? CATEGORY_TRANSITION_MS : 0)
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
      spuForm.ingredientRows = ingredientRowsFrom(spu?.activeIngredients)
      spuForm.keywordRows = keywordRowsFrom(spu?.searchKeywords)
      spuDialogVisible.value = true
    }

    async function saveSpu() {
      if (!(await validate(spuFormRef))) return
      await withSaving(async () => {
        const creating = !spuForm.id
        const payload = {
          ...spuForm,
          activeIngredients: spuForm.ingredientRows
            .map(item => ({ name: item.name.trim(), amount: item.amount.trim() }))
            .filter(item => item.name),
          searchKeywords: spuForm.keywordRows
            .map(item => item.value.trim())
            .filter(Boolean)
            .join(' ')
        }
        delete payload.id
        delete payload.ingredientRows
        delete payload.keywordRows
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
        await drugApi.replaceSpuCategories(selectedSpuId.value, relationCategoryIds.value)
        await loadAll()
        ElMessage.success('分类归属已保存')
      })
    }

    function openImageDialog(image) {
      clearImageFile()
      Object.assign(imageForm, emptyImageForm(), image || {}, { spuId: selectedSpuId.value })
      if (image?.previewUrl) imageFilePreview.value = image.previewUrl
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
      imageFilePreviewOwned.value = true
    }

    function releaseImageFilePreview() {
      if (imageFilePreviewOwned.value && imageFilePreview.value.startsWith('blob:')) {
        URL.revokeObjectURL(imageFilePreview.value)
      }
      imageFilePreviewOwned.value = false
    }

    function clearImageFile() {
      releaseImageFilePreview()
      imageBinaryFile.value = null
      imageFilePreview.value = ''
    }

    async function loadImagePreviews(imageData) {
      releaseLoadedImageUrls()
      return Promise.all(imageData.map(async image => {
        try {
          const blob = await drugApi.loadImage(image.contentUrl)
          const previewUrl = URL.createObjectURL(blob)
          loadedImageObjectUrls.add(previewUrl)
          return { ...image, previewUrl }
        } catch {
          return { ...image, previewUrl: '' }
        }
      }))
    }

    function releaseLoadedImageUrls() {
      loadedImageObjectUrls.forEach(url => URL.revokeObjectURL(url))
      loadedImageObjectUrls.clear()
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
      return skusBySpuId.value.get(spuId) || []
    }

    function spuCategories(spuId) {
      return categoriesBySpuId.value.get(spuId) || []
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
      return categoryDrugCountById.value.get(categoryId) || 0
    }

    function availableStock(spuId) {
      return availableStockBySpuId.value.get(spuId) || 0
    }

    function wait(milliseconds) {
      return new Promise(resolve => window.setTimeout(resolve, milliseconds))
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

    function emptyIngredientRow() {
      return { name: '', amount: '' }
    }

    function emptyKeywordRow() {
      return { value: '' }
    }

    function normalizeIngredients(value) {
      if (typeof value === 'string') {
        try {
          value = JSON.parse(value)
        } catch {
          return value.trim() ? [{ name: value.trim(), amount: '' }] : []
        }
      }
      if (!Array.isArray(value)) return []
      return value
        .map(item => typeof item === 'string'
          ? { name: item.trim(), amount: '' }
          : { name: String(item?.name || '').trim(), amount: String(item?.amount || '').trim() })
        .filter(item => item.name)
    }

    function ingredientRowsFrom(value) {
      const rows = normalizeIngredients(value)
      return rows.length ? rows : [emptyIngredientRow()]
    }

    function keywordRowsFrom(value) {
      const rows = String(value || '')
        .split(/[\s,，、;；]+/)
        .map(item => item.trim())
        .filter(Boolean)
        .map(value => ({ value }))
      return rows.length ? rows : [emptyKeywordRow()]
    }

    function addIngredientRow() {
      spuForm.ingredientRows.push(emptyIngredientRow())
    }

    function removeIngredientRow(index) {
      if (spuForm.ingredientRows.length > 1) spuForm.ingredientRows.splice(index, 1)
    }

    function addKeywordRow() {
      spuForm.keywordRows.push(emptyKeywordRow())
    }

    function removeKeywordRow(index) {
      if (spuForm.keywordRows.length > 1) spuForm.keywordRows.splice(index, 1)
    }

    function matchesKeyword(text, keyword) {
      if (!keyword) return true
      return keyword.split(/\s+/).filter(Boolean).every(word => text.includes(word))
    }

    function ingredientsToText(value) {
      return normalizeIngredients(value)
        .map(item => typeof item === 'string' ? item : `${item.name || ''}${item.amount ? ` | ${item.amount}` : ''}`)
        .filter(Boolean)
        .join('\n')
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
    onBeforeUnmount(() => {
      clearSpuImage()
      clearImageFile()
      releaseLoadedImageUrls()
    })

    return {
      loading, saving, categories, spus, skus,
      relations, images, categorySpus, categoryKeyword, expandedCategoryIds,
      spuKeyword, spuStatusFilter, selectedCategoryId, catalogLoading, categoryDialogVisible,
      spuDialogVisible, skuDialogVisible, imageDialogVisible, manageDrawerVisible, manageTab,
      selectedSpuId, relationCategoryIds, spuImageFile, spuImagePreview, imageBinaryFile,
      imageFilePreview, imageFilePreviewOwned, loadedImageObjectUrls, categoryFormRef, spuFormRef,
      skuFormRef, imageFormRef, emptyCategoryForm, emptySpuForm, emptySkuForm,
      emptyImageForm, categoryForm, spuForm, skuForm, imageForm,
      categoryRules, spuRules, skuRules, imageRules, activeCategories,
      activeCategoryCount, warningSkuCount, selectedSpu, selectedSkus, selectedImages,
      selectedCategory, selectedCategoryHasChildren, catalogSpus, coverUrlBySpuId, visibleCategoryRows,
      filteredSpus, parentCategoryOptions, categoryOptions, loadAll, selectCategory,
      selectCategoryRow, toggleCategory, isCategoryExpanded, openCategoryDialog, saveCategory,
      deleteCategory, openSpuDialog, saveSpu, categoryOptionLabel, handleSpuImageChange,
      validateImageFile, releaseSpuImagePreview, clearSpuImage, deleteSpu, openManage,
      openSkuDialog, saveSku, deleteSku, saveRelations, openImageDialog,
      saveImage, handleImageFileChange, releaseImageFilePreview, clearImageFile, loadImagePreviews,
      releaseLoadedImageUrls, deleteImage, spuSkus, spuCategories, drugCoverUrl,
      descendantCategoryIds, categoryDrugCount, availableStock, isWarningSku, syncRelationSelection,
      imageSkuLabel, emptyIngredientRow, emptyKeywordRow, normalizeIngredients, ingredientRowsFrom,
      keywordRowsFrom, addIngredientRow, removeIngredientRow, addKeywordRow, removeKeywordRow,
      matchesKeyword, ingredientsToText, ingredientSummary, spuStatusLabel, spuStatusType,
      formatTime, formatFileSize, money, validate, withSaving,
      showError, confirmDelete
    }
  }
}
