<template>
  <div class="main-content">
    <div style="width: 80%; background-color: white; margin: 30px auto; border-radius: 20px">
      <div style="padding-bottom: 10px">
        <div style="font-size: 18px; color: #000000FF; line-height: 80px; border-bottom: #b31fbf 1px solid;">
          <div style="margin-left: 20px">我的订单（{{ ordersData.length }} 个）</div>
        </div>
        <div class="search" style="margin-top: 5px;margin-left: 10px">
          <el-input placeholder="请输入订单编号" style="width: 200px" v-model="orderId"></el-input>
          <el-select v-model="status" clearable placeholder="请选择订单状态">
            <el-option v-for="item in options" :key="item.value" :label="item.label" :value="item.value">
            </el-option>
          </el-select>
          <el-select v-model="state" clearable placeholder="请选择支付状态">
            <el-option v-for="item in options1" :key="item.value" :label="item.label" :value="item.value">
            </el-option>
          </el-select>
          <el-button type="info" plain style="margin-left: 10px" @click="loadOrders(1)">查询</el-button>
          <el-button type="warning" plain style="margin-left: 10px" @click="reset">重置</el-button>
        </div>
        <div style="margin: 20px 0; padding: 0 50px">
          <div class="table">
            <el-table :data="ordersData" strip>
              <!-- 新增的合并列 -->
              <el-table-column label="商品宝贝" width="300px">
                <template v-slot="scope">
                  <!-- 商品图片 -->
                  <div class="item-box">
                    <div><strong>商品图片：</strong>
                      <el-image style="width: 80px; height: 60px; border-radius: 3px"
                                v-if="scope.row.goodsImg" :src="scope.row.goodsImg"
                                :preview-src-list="[scope.row.goodsImg]"></el-image>
                    </div>

                    <!-- 商品名称 -->
                    <div><strong>商品名称：</strong><a :href="'/front/detail?id=' + scope.row.goodsId">{{ scope.row.goodsName }}</a></div>
                    <div><strong>商品价格：</strong>{{ scope.row.goodsPrice }} / {{ scope.row.goodsUnit }}</div>
                  </div>



                </template>
              </el-table-column>

              <!-- 其他列保持不变 -->

              <el-table-column prop="orderId" label="订单编号"></el-table-column>
              <el-table-column prop="businessName" label="店铺名称">
                <template v-slot="scope">
                  <a :href="'/front/business?id=' + scope.row.businessId">{{ scope.row.businessName }}</a>
                </template>
              </el-table-column>
              <el-table-column prop="num" label="商品数量"></el-table-column>
              <el-table-column prop="price" label="订单总价"></el-table-column>
              <el-table-column prop="username" label="收货人"></el-table-column>
              <el-table-column prop="useraddress" label="收货地址"></el-table-column>
              <el-table-column prop="phone" label="联系电话"></el-table-column>
              <el-table-column prop="status" label="订单状态"></el-table-column>
              <el-table-column prop="state" label="支付状态"></el-table-column>
              <el-table-column label="操作" align="center" width="180">

                <!-- 操作列的代码保持不变 -->
                <template v-slot="scope">
                  <div class="item2-box"><el-button size="mini" type="primary" v-if="scope.row.status === '待收货'" plain
                                                    @click="updateStatus(scope.row, '已完成')">确认收货</el-button>
                    <el-button size="mini" type="primary" v-if="scope.row.status === '已完成'" plain
                               @click="addComment(scope.row)">评价</el-button>
                    <el-button size="mini" type="primary"
                               v-if="scope.row.state === '已支付' && scope.row.status != '订单已取消'" plain
                               @click="updateStatus(scope.row, '申请退货中')">申请退货</el-button>
                    <el-button size="mini" type="primary" v-if="scope.row.state === '未支付'" plain
                               @click="pay(scope.row)">去支付</el-button>
                    <el-button size="mini" type="danger" plain @click="del(scope.row.id)">删除</el-button> </div>

                </template>


              </el-table-column>
            </el-table>

            <!-- 分页代码保持不变 -->
            <div class="pagination" style="margin-top: 20px">
              <el-pagination background @current-change="handleCurrentChange" :current-page="pageNum"
                             :page-sizes="[5, 10, 20]" :page-size="pageSize" layout="total, prev, pager, next"
                             :total="total">
              </el-pagination>
            </div>
          </div>
        </div>
      </div>
    </div>
    <el-dialog title="请输入评价内容" :visible.sync="fromVisible" width="40%" :close-on-click-modal="false" destroy-on-close>
      <el-form :model="form" label-width="100px" style="padding-right: 50px" :rules="rules" ref="formRef">
        <el-form-item label="评价内容" prop="username">
          <el-input type="textarea" v-model="form.content" placeholder="请输入评价内容"></el-input>
        </el-form-item>
      </el-form>

      <div slot="footer" class="dialog-footer">
        <el-button @click="fromVisible = false">取 消</el-button>
        <el-button type="primary" @click="save">确 定</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>

export default {

  data() {
    return {
      user: JSON.parse(localStorage.getItem('xm-user') || '{}'),
      ordersData: [],
      pageNum: 1,   // 当前的页码
      pageSize: 10,  // 每页显示的个数
      total: 0,
      orderId: null,
      form: {},
      fromVisible: false,
      options: [{
        value: '未发货',
        label: '未发货'
      }, {
        value: '待收货',
        label: '待收货'
      }, {
        value: '已评价',
        label: '已评价'
      }, {
        value: '订单已取消',
        label: '订单已取消'
      }, {
        value: '已完成',
        label: '已完成'
      }],
      options1: [{
        value: '已支付',
        label: '已支付'
      }, {
        value: '未支付',
        label: '未支付'
      }],
      status: '',
      state: ''
    }
  },
  mounted() {
    this.loadOrders(1)
  },
  // methods：本页面所有的点击事件或者其他函数定义区
  methods: {
    loadOrders(pageNum) {
      if (pageNum) this.pageNum = pageNum
      this.$request.get('/orders/selectPage', {
        params: {
          pageNum: this.pageNum,
          pageSize: this.pageSize,
          orderId: this.orderId,
          status: this.status,
          state: this.state,
        }
      }).then(res => {
        if (res.code === '200') {
          this.ordersData = res.data?.list
          this.total = res.data?.total
        } else {
          this.$message.error(res.msg)
        }
      })
    },
    navTo(url) {
      location.href = url
    },
    del(id) {
      this.$request.delete('/orders/delete/' + id).then(res => {
        if (res.code === '200') {
          this.$message.success('删除成功')
          this.loadOrders(1)
        } else {
          this.$message.error(res.msg)
        }
      })
    },
    handleCurrentChange(pageNum) {
      this.loadOrders(pageNum)
    },
    updateStatus(row, status) {
      this.form = row
      this.form.status = status
      this.$request.put('/orders/update', this.form).then(res => {
        if (res.code === '200') {
          this.$message.success('操作成功')
        } else {
          this.$message.error(res.msg)
        }
      })
    },
    // pay(row) {
    //   window.open("http://localhost:20002/alipay/pay?subject=模拟沙箱支付" + "&traceNo=" + row.orderId + "&totalAmount=" + row.goodsPrice + "&id=" + row.orderId)
    // },
    addComment(row) {
      this.fromVisible = true
      this.form = row
    },
    reset() {
      this.orderId = null
      this.status = '';
      this.state = '';
      this.loadOrders(1)
    },
    save() {
      let data = {
        userId: this.user.id,
        businessId: this.form.businessId,
        goodsId: this.form.goodsId,
        content: this.form.content,
      }
      this.$request.post('/comment/add', data).then(res => {
        if (res.code === '200') {
          this.$message.success('评价成功')
          this.fromVisible = false
          this.updateStatus(this.form, '已评价')
          this.form = {}
        } else {
          this.$message.error(res.msg)
        }
      })
    }
  }
}
</script>

<style>
.item-box {
  background-color: #f0f0f0; /* 灰色背景 */
  border-radius: 10px; /* 圆角 */
  padding: 5px 10px; /* 内边距 */
  margin-bottom: 5px; /* 元素之间的间隔 */
}
.item2-box{
  background-color: rgb(238, 235, 253); /* 灰色背景 */
  border-radius: 10px; /* 圆角 */
  padding: 5px 10px; /* 内边距 */
  margin-bottom: 5px; /* 元素之间的间隔 */
}

</style>
