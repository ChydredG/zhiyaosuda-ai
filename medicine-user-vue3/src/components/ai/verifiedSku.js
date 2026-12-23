// AI 入口只接受原商品、原规格和完整库存信息。普通商品浏览沿用自己的选规格逻辑。
export function verifiedSku(detail, spuId, skuId) {
  if (!spuId || !skuId || String(detail?.spu?.id) !== String(spuId)) return null
  if (!['OTC_A', 'OTC_B'].includes(detail.spu.otcType)) return null
  const sku = detail.skus?.find(item => String(item.id) === String(skuId))
  if (!sku || (sku.spuId != null && String(sku.spuId) !== String(spuId))) return null
  if (sku.status != null && Number(sku.status) !== 1) return null
  if (!sku.inStock || sku.inventoryUnavailable) return null
  return Number(sku.availableStock) >= Math.max(1, Number(sku.minPurchaseQuantity || 1)) ? sku : null
}
