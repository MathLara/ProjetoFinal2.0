import type { IProduct } from "@/commons/types";
import { api } from "@/lib/axios";

export const defaultProductImage = "/assets/images/product-example.jpg";

export const productImageUrl = (product: IProduct): string => {
  if (product.imageName && product.id) {
    return `${api.defaults.baseURL}/products/${product.id}/image?v=${encodeURIComponent(product.imageName)}`;
  }
  return product.imagemUrl || defaultProductImage;
};
