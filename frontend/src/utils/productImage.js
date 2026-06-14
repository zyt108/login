const BROKEN_HOSTS = ['example.com', 'placeholder.com', 'picsum.photos']



const PLACEHOLDER_PRODUCT = '/demo/placeholder-product.jpg'

const PLACEHOLDER_CATEGORY = '/demo/categories/electronics.jpg'



export function isUsableImageUrl(url) {

  if (!url || typeof url !== 'string') return false

  if (url.startsWith('/demo/')) return true

  return !BROKEN_HOSTS.some((host) => url.includes(host))

}



export function productCover(images, productId, index = 0) {

  const list = Array.isArray(images) ? images.filter(isUsableImageUrl) : []

  if (list.length > index) return list[index]

  if (list.length > 0) return list[0]

  return PLACEHOLDER_PRODUCT

}



export function productGallery(images, productId, count = 3) {

  const list = Array.isArray(images) ? images.filter(isUsableImageUrl) : []

  if (list.length > 0) return list

  return [PLACEHOLDER_PRODUCT]

}



export function categoryCover(category, fallbackSeed = 'category') {

  if (category?.coverImage && isUsableImageUrl(category.coverImage)) {

    return category.coverImage

  }

  return PLACEHOLDER_CATEGORY

}


