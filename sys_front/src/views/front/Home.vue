<template>
  <div class="main-content">
    <div style="height: 60px; background-color: #C566F6FF"></div>
    <div style="display: flex">
      <div class="left"></div>
      <div style="width: 66%; background-color: white; margin-bottom: 50px">
        <div style="color: #FE0137FF; margin: 15px 0 15px 18px; font-weight: bold; font-size: 16px">主题市场</div>
        <div style="display: flex; margin: 0 25px; min-height: 550px; height: auto; align-items: flex-start">
          <div class="market-left" @mouseleave="activeType = null">
            <div
              class="market-type-item"
              v-for="item in typeData"
              :key="item.id"
              @mouseenter="activeType = item"
            >
              <img :src="item.img" alt="" class="market-type-icon">
              <div class="market-type-name">
                <a href="#" @click="navTo('/front/type?id=' + item.id)">{{item.name}}</a>
              </div>
              <i class="el-icon-arrow-right market-type-arrow"></i>
            </div>

            <div class="market-sub-panel" v-if="activeType">
              <div class="market-sub-title">{{ activeType.name }} 热门</div>
              <div class="market-sub-links">
                <a href="#" @click="navTo('/front/type?id=' + activeType.id)">精选{{ activeType.name }}</a>
                <a href="#" @click="navTo('/front/type?id=' + activeType.id)">热卖{{ activeType.name }}</a>
                <a href="#" @click="navTo('/front/type?id=' + activeType.id)">新品{{ activeType.name }}</a>
              </div>
            </div>
          </div>
          <div style="flex: 5; margin-top: 15px">
            <div>
              <el-carousel height="300px" style="border-radius: 10px">
                <el-carousel-item v-for="item in carousel_top">
                  <img :src="item" alt="" style="width: 100%; height: 300px; border-radius: 10px">
                </el-carousel-item>
              </el-carousel>
            </div>
            <div style="margin-top: 30px; display: flex">
              <div style="flex: 1">
                <el-carousel height="300px" style="border-radius: 10px">
                  <el-carousel-item v-for="item in carousel_left">
                    <img :src="item" alt="" style="width: 100%; height: 200px; border-radius: 10px">
                  </el-carousel-item>
                </el-carousel>
              </div>
              <div style="flex: 1; margin-left: 5px">
                <el-carousel height="300px" style="border-radius: 10px">
                  <el-carousel-item v-for="item in carousel_right">
                    <img :src="item" alt="" style="width: 100%; height: 200px; border-radius: 10px">
                  </el-carousel-item>
                </el-carousel>
              </div>
            </div>
          </div>
          <div style="flex: 3; background-color: #F3F3F3FF; margin-top: 15px; margin-left: 15px; border-radius: 10px">
            <div style="text-align: center; margin-top: 30px">
              <img @click="navTo('/front/person')" :src="user.avatar" alt="" style="width: 80px; height: 80px; border-radius: 50%">
              <div style="margin-top: 10px">Hi，{{user.name}}</div>
            </div>
            <div style="margin-top: 20px; padding: 0 15px">
              <img src="@/assets/imgs/right.png" alt="" style="height: 150px; width: 100%; border-radius: 20px">
            </div>
            <div style="margin: 20px 10px 10px 10px; width: 250px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis">
              <i class="el-icon-bell"></i>
              <span style="font-weight: bold">公告</span>
              <span style="color: #666666;">：{{ top }}</span>
            </div>
            <div style="display: flex; margin-top: 50px">
              <div style="flex: 1; text-align: center">
                <a href="#" @click="navTo('/front/collect')">
                  <img src="@/assets/imgs/收藏.png" alt="" style="height: 25px; width: 25px">
                  <div>我的收藏</div>
                </a>
              </div>
              <div style="flex: 1; text-align: center">
                <a href="#" @click="navTo('/front/address')">
                  <img src="@/assets/imgs/店铺.png" alt="" style="height: 25px; width: 25px">
                  <div>我的地址</div>
                </a>
              </div>
              <div style="flex: 1; text-align: center">
                <a href="#" @click="navTo('/front/cart')">
                  <img src="@/assets/imgs/购物车.png" alt="" style="height: 25px; width: 25px">
                  <div>我的购物车</div>
                </a>
              </div>
              <div style="flex: 1; text-align: center">
                <a href="#" @click="navTo('/front/orders')">
                  <img src="@/assets/imgs/订单.png" alt="" style="height: 25px; width: 25px">
                  <div>我的订单</div>
                </a>
              </div>
            </div>
          </div>
        </div>
        <div class="section-title">热卖商品</div>
        <div class="goods-wrapper">
          <el-row>
            <el-col :span="5" v-for="item in goodsData">
              <img @click="navTo('/front/detail?id=' + item.id)" :src="item.img" alt="" class="goods-img">
              <div class="goods-name">{{item.name}}</div>
              <div class="goods-price">￥ {{item.price}} / {{item.unit}}</div>
            </el-col>
          </el-row>
        </div>
        <div class="section-title">猜你喜欢</div>
        <div class="goods-wrapper">
          <el-row>
            <el-col :span="5" v-for="item in recommendData">
              <img @click="navTo('/front/detail?id=' + item.id)" :src="item.img" alt="" class="goods-img">
              <div class="goods-name">{{item.name}}</div>
              <div class="goods-price">￥ {{item.price}} / {{item.unit}}</div>
            </el-col>
          </el-row>
        </div>
      </div>
      <div class="right"></div>
    </div>
  </div>
</template>

<script>

export default {

  data() {
    return {
      user: JSON.parse(localStorage.getItem('xm-user') || '{}'),
      typeData: [],
      top: null,
      notice: [],
      goodsData: [],
      recommendData: [],
      activeType: null,
      carousel_top: [
        require('@/assets/imgs/carousel-1.png'),
        require('@/assets/imgs/carousel-2.png'),
        require('@/assets/imgs/carousel-9.png'),
      ],
      carousel_left: [
        require('@/assets/imgs/carousel-3.png'),
        require('@/assets/imgs/carousel-4.png'),
        require('@/assets/imgs/carousel-5.png'),
      ],
      carousel_right: [
        require('@/assets/imgs/carousel-6.png'),
        require('@/assets/imgs/carousel-7.png'),
        require('@/assets/imgs/carousel-8.png'),
      ],
    }
  },
  mounted() {
    this.loadType()
    this.loadNotice()
    this.loadGoods()
    this.loadRecommend()
  },
  // methods：本页面所有的点击事件或者其他函数定义区
  methods: {
    loadRecommend() {
      this.$request.get('/goods/recommend').then(res => {
        if (res.code === '200') {
          this.recommendData = res.data
        } else {
          this.$message.error(res.msg)
        }
      })
    },
    loadType() {
      this.$request.get('/type/selectAll').then(res => {
        if (res.code === '200') {
          this.typeData = res.data
        } else {
          this.$message.error(res.msg)
        }
      })
    },
    loadNotice() {
      this.$request.get('/notice/selectAll').then(res => {
        this.notice = res.data
        let i = 0
        if (this.notice && this.notice.length) {
          this.top = this.notice[0].content
          setInterval(() => {
            this.top = this.notice[i].content
            i++
            if (i === this.notice.length) {
              i = 0
            }
          }, 2500)
        }
      })
    },
    loadGoods() {
      this.$request.get('/goods/selectTop15').then(res => {
        if (res.code === '200') {
          this.goodsData = res.data
        } else {
          this.$message.error(res.msg)
        }
      })
    },
    navTo(url) {
      location.href = url
    },
  }
}
</script>

<style scoped>
.main-content {
  min-height: 100vh;
  /*overflow: hidden;*/
  background-size: 100%;
  background-image: url('@/assets/imgs/img.png');
}
.left {
  width: 17%;
  background-repeat: no-repeat;
  background-image: url('@/assets/imgs/left-img.png');
}
.right {
  width: 17%;
  background-repeat: no-repeat;
  background-image: url('@/assets/imgs/right-img.png')
}

.market-left {
  flex: 2;
  padding: 8px 0;
  position: relative;
  background: #f7f7f7;
  border-radius: 10px;
}

.market-type-item {
  display: flex;
  align-items: center;
  color: #666666FF;
  margin: 4px 6px;
  padding: 10px 10px;
  border-radius: 8px;
  line-height: 1;
  transition: all 0.2s;
}

.market-type-item:hover {
  background: #fff;
  color: #ff5000;
}

.market-type-icon {
  height: 20px;
  width: 20px;
  flex-shrink: 0;
}

.market-type-name {
  margin-left: 10px;
  font-size: 14px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  flex: 1;
}

.market-type-arrow {
  color: #bdbdbd;
  font-size: 12px;
}

.market-type-item:hover .market-type-arrow {
  color: #ff5000;
}

.market-type-name a {
  color: inherit;
  text-decoration: none;
}

.market-sub-panel {
  position: absolute;
  left: calc(100% + 10px);
  top: 8px;
  width: 220px;
  min-height: 220px;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.12);
  padding: 16px 14px;
  z-index: 10;
}

.market-sub-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin-bottom: 12px;
}

.market-sub-links {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 8px;
}

.market-sub-links a {
  color: #666;
  background: #f6f6f6;
  border-radius: 12px;
  padding: 4px 10px;
  text-decoration: none;
  font-size: 13px;
}

.market-sub-links a:hover {
  color: #fff;
  background: #ff5000;
}

.section-title {
  margin: 40px 0 0 15px;
  height: 40px;
  background-color: #04BF04FF;
  font-size: 20px;
  color: #fff;
  width: 130px;
  font-weight: bold;
  line-height: 40px;
  text-align: center;
  border-radius: 20px;
}

.goods-wrapper {
  margin: 10px 5px 0 5px;
}

.goods-img {
  width: 100%;
  height: 175px;
  border-radius: 10px;
  border: #cccccc 1px solid;
}

.goods-name {
  margin-top: 10px;
  font-weight: 500;
  font-size: 16px;
  width: 180px;
  color: #000000FF;
  text-overflow: ellipsis;
  overflow: hidden;
  white-space: nowrap;
}

.goods-price {
  margin-top: 5px;
  font-size: 20px;
  color: #FF5000FF;
}

.el-col-5{
  width: 20%;
  max-width: 20%;
  padding: 10px 10px;
}
</style>