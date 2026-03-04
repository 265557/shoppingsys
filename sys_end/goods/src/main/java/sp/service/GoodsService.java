package sp.service;

import cn.hutool.core.util.ObjectUtil;
import com.example.common.enums.RoleEnum;
import com.example.entity.*;
import com.example.mapper.*;
import com.example.utils.CommonTokenUtil;
import com.example.utils.UserCF;
import com.feign.AccountFeignService;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * 商品信息表业务处理
 **/
@Service
public class GoodsService {

    @Resource
    private GoodsMapper goodsMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private CollectMapper collectMapper;
    @Resource
    private CommentMapper commentMapper;
    @Resource
    private CartMapper cartMapper;
    @Resource
    private OrdersMapper ordersMapper;
    @Resource
    private AccountFeignService accountFeignService;
    @Resource
    private GoodsSeckillService goodsSeckillService;
    @Resource
    private Cache<Integer, Goods> goodsLocalCache;

    @PostConstruct
    public void initSeckillStockCache() {
        goodsSeckillService.warmupStockToRedis();
    }

    /**
     * 新增
     */
    public void add(Goods goods) {

        Account currentUser = accountFeignService.getAccount(CommonTokenUtil.getToken());
        if (RoleEnum.BUSINESS.name().equals(currentUser.getRole())) {
            goods.setBusinessId(currentUser.getId());
        }
        goodsMapper.insert(goods);
        goodsSeckillService.cacheGoodsDetail(goods.getId(), goods);
        goodsLocalCache.put(goods.getId(), goods);
    }

    /**
     * 删除
     */
    public void deleteById(Integer id) {
        goodsMapper.deleteById(id);
        goodsLocalCache.invalidate(id);
    }

    /**
     * 批量删除
     */
    public void deleteBatch(List<Integer> ids) {
        for (Integer id : ids) {
            goodsMapper.deleteById(id);
            goodsLocalCache.invalidate(id);
        }
    }

    /**
     * 修改
     */
    public void updateById(Goods goods) {
        goodsMapper.updateById(goods);
        goodsSeckillService.cacheGoodsDetail(goods.getId(), goods);
        goodsLocalCache.put(goods.getId(), goods);
    }

    /**
     * 根据ID查询（Caffeine + Redis 二级缓存）
     */
    public Goods selectById(Integer id) {
        Goods localGoods = goodsLocalCache.getIfPresent(id);
        if (localGoods != null) {
            return localGoods;
        }

        String json = goodsSeckillService.getCachedGoodsJson(id);
        if (json != null && !json.isEmpty()) {
            Goods redisGoods = com.alibaba.fastjson2.JSON.parseObject(json, Goods.class);
            goodsLocalCache.put(id, redisGoods);
            return redisGoods;
        }

        Goods dbGoods = goodsMapper.selectById(id);
        if (dbGoods != null) {
            goodsSeckillService.cacheGoodsDetail(id, dbGoods);
            goodsLocalCache.put(id, dbGoods);
        }
        return dbGoods;
    }

    /**
     * 查询所有
     */
    public List<Goods> selectAll(Goods goods) {
        return goodsMapper.selectAll(goods);
    }

    /**
     * 分页查询
     */
    public PageInfo<Goods> selectPage(Goods goods, Integer pageNum, Integer pageSize) {
        Account currentUser = accountFeignService.getAccount(CommonTokenUtil.getToken());

        if (RoleEnum.BUSINESS.name().equals(currentUser.getRole())) {
            goods.setBusinessId(currentUser.getId());
        }
        PageHelper.startPage(pageNum, pageSize);
        List<Goods> list = goodsMapper.selectAll(goods);
        return PageInfo.of(list);
    }

    public List<Goods> selectTop15() {
        return goodsMapper.selectTop15();
    }

    public List<Goods> selectByTypeId(Integer id) {
        return goodsMapper.selectByTypeId(id);
    }

    public List<Goods> selectByBusinessId(Integer id) {
        return goodsMapper.selectByBusinessId(id);
    }

    public List<Goods> selectByName(String name) {
        return goodsMapper.selectByName(name);
    }

    public List<Goods> recommend() {
        Account currentUser = accountFeignService.getAccount(CommonTokenUtil.getToken());

        if (ObjectUtil.isEmpty(currentUser)) {
            return new ArrayList<>();
        }
        List<Collect> allCollects = collectMapper.selectAll(null);
        List<Cart> allCarts = cartMapper.selectAll(null);
        List<Orders> allOrders = ordersMapper.selectAllOKOrders();
        List<Comment> allComments = commentMapper.selectAll(null);
        List<User> allUsers = userMapper.selectAll(null);
        List<Goods> allGoods = goodsMapper.selectAll(null);

        List<RelateDTO> data = new ArrayList<>();

        for (Goods goods : allGoods) {
            Integer goodsId = goods.getId();
            for (User user : allUsers) {
                Integer userId = user.getId();
                int index = 1;
                Optional<Collect> collectOptional = allCollects.stream().filter(x -> x.getGoodsId().equals(goodsId) && x.getUserId().equals(userId)).findFirst();
                if (collectOptional.isPresent()) {
                    index += 1;
                }
                if (!CollectionUtils.isEmpty(allCarts)) {
                    Optional<Cart> cartOptional = allCarts.stream().filter(x -> goodsId.equals(x.getGoodsId()) && userId.equals(x.getUserId())).findFirst();
                    if (cartOptional.isPresent()) {
                        index += 2;
                    }
                }

                Optional<Orders> ordersOptional = allOrders.stream().filter(x -> x.getGoodsId().equals(goodsId) && x.getUserId().equals(userId)).findFirst();
                if (ordersOptional.isPresent()) {
                    index += 3;
                }
                Optional<Comment> commentOptional = allComments.stream().filter(x -> x.getGoodsId().equals(goodsId) && x.getUserId().equals(userId)).findFirst();
                if (commentOptional.isPresent()) {
                    index += 2;
                }
                if (index > 1) {
                    RelateDTO relateDTO = new RelateDTO(userId, goodsId, index);
                    data.add(relateDTO);
                }
            }
        }

        List<Integer> goodsIds = UserCF.recommend(currentUser.getId(), data);
        return goodsIds.stream().map(goodsId -> allGoods.stream()
                        .filter(x -> x.getId().equals(goodsId)).findFirst().orElse(null))
                .limit(10).collect(Collectors.toList());
    }

    private List<Goods> getRandomGoods(int num) {
        List<Goods> list = new ArrayList<>(num);
        List<Goods> goods = goodsMapper.selectAll(null);
        for (int i = 0; i < num; i++) {
            int index = new Random().nextInt(goods.size());
            list.add(goods.get(index));
        }
        return list;
    }
}
