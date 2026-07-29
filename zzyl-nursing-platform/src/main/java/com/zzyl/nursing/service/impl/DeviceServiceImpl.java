package com.zzyl.nursing.service.impl;

import java.time.LocalDateTime;
import java.util.*;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huaweicloud.sdk.iotda.v5.IoTDAClient;
import com.huaweicloud.sdk.iotda.v5.model.*;
import com.zzyl.common.constant.CacheConstants;
import com.zzyl.common.core.domain.AjaxResult;
import com.zzyl.common.exception.base.BaseException;
import com.zzyl.common.utils.DateTimeZoneConverter;
import com.zzyl.common.utils.DateUtils;
import com.zzyl.common.utils.StringUtils;
import com.zzyl.nursing.dto.DeviceDto;
import com.zzyl.nursing.vo.DeviceDetailVo;
import com.zzyl.nursing.vo.ProductVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.zzyl.nursing.mapper.DeviceMapper;
import com.zzyl.nursing.domain.Device;
import com.zzyl.nursing.service.IDeviceService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.web.client.RestTemplate;

/**
 * 设备Service业务层处理
 * 
 * @author zyc
 * @date 2026-07-28
 */
@Service
public class DeviceServiceImpl extends ServiceImpl<DeviceMapper, Device> implements IDeviceService
{
    @Autowired
    private DeviceMapper deviceMapper;

    @Autowired
    private IoTDAClient ioTDAClient;

    @Autowired
    private RedisTemplate<String,String> redisTemplate;

    /**
     * 查询设备
     * 
     * @param id 设备主键
     * @return 设备
     */
    @Override
    public Device selectDeviceById(Long id)
    {
        return getById(id);
    }

    /**
     * 查询设备列表
     * 
     * @param device 设备
     * @return 设备
     */
    @Override
    public List<Device> selectDeviceList(Device device)
    {
        return deviceMapper.selectDeviceList(device);
    }

    /**
     * 新增设备
     * 
     * @param device 设备
     * @return 结果
     */
    @Override
    public int insertDevice(Device device)
    {
        return save(device) ? 1 : 0;
    }

    /**
     * 修改设备
     * 
     * @param device 设备
     * @return 结果
     */
    @Override
    public int updateDevice(Device device)
    {
        return updateById(device) ? 1 : 0;
    }

    /**
     * 批量删除设备
     * 
     * @param ids 需要删除的设备主键
     * @return 结果
     */
    @Override
    public int deleteDeviceByIds(Long[] ids)
    {
        return removeByIds(Arrays.asList(ids)) ? 1 : 0;
    }

    /**
     * 删除设备信息
     * 
     * @param id 设备主键
     * @return 结果
     */
    @Override
    public int deleteDeviceById(Long id)
    {
        return removeById(id) ? 1 : 0;
    }

    @Override
    public void syncProductList() {
        ListProductsRequest listProductsRequest = new ListProductsRequest();
        //请求条数
        listProductsRequest.setLimit(50);
        ListProductsResponse response = ioTDAClient.listProducts(listProductsRequest);
        List<ProductSummary> products = response.getProducts();

        if(response.getHttpStatusCode() != 200) {
            throw new BaseException("物联网接口 - 查询产品，同步失败");
        }

        //放入缓存
        redisTemplate.opsForValue().set(CacheConstants.CAPTCHA_CODE_KEY, JSONUtil.toJsonStr(products));
    }

    /**
     * 查询所有产品列表
     * @return
     */
    @Override
    public List<ProductVo> allProduct() {
        //从缓存获取数据
        String s = redisTemplate.opsForValue().get(CacheConstants.CAPTCHA_CODE_KEY);
        //转换成对象集合
        List<ProductVo> list = JSONUtil.toList(s, ProductVo.class);

        if(list == null || list.size() == 0) {
            return Collections.emptyList();
        }

        return list;
    }

    /**
     * 注册设备
     * @param dto
     */
    @Override
    public void registerDevice(DeviceDto dto) {
        // 判断设备名称是否存在
        long count = count(Wrappers.<Device>lambdaQuery().eq(Device::getDeviceName, dto.getDeviceName()));
        if(count > 0) {
            throw new BaseException("设备名称已存在，请重新输入");
        }

        // 判断设备标识是否存在
        count = count(Wrappers.<Device>lambdaQuery().eq(Device::getNodeId, dto.getNodeId()));
        if(count > 0) {
            throw new BaseException("设备标识码已存在，请重新输入");
        }

        // 判断同一位置是否绑定了相同的产品
        count = count(Wrappers.<Device>lambdaQuery()
                .eq(Device::getProductKey, dto.getProductKey())
                .eq(Device::getBindingLocation, dto.getBindingLocation())
                .eq(Device::getLocationType, dto.getLocationType())
                .eq(dto.getPhysicalLocationType() != null, Device::getPhysicalLocationType, dto.getPhysicalLocationType()));
        if(count > 0) {
            throw new BaseException("该老人/位置已绑定该产品，请重新选择");
        }

        // 注册设备--->IoT平台
        AddDeviceRequest request = new AddDeviceRequest();
        AddDevice body = new AddDevice();
        body.withProductId(dto.getProductKey());
        body.withDeviceName(dto.getDeviceName());
        body.withNodeId(dto.getNodeId());

        // 秘钥设置
        AuthInfo authInfo = new AuthInfo();
        String secret = UUID.randomUUID().toString().replaceAll("-", "");
        authInfo.withSecret(secret);
        body.setAuthInfo(authInfo);
        request.setBody(body);

        AddDeviceResponse response;
        try {
            response = ioTDAClient.addDevice(request);
        } catch (Exception e) {
            e.printStackTrace();
            throw new BaseException("物联网接口 - 注册设备，调用失败");
        }
        // 本地保存设备
        // 属性拷贝
        Device device = BeanUtil.toBean(dto, Device.class);
        // 秘钥
        device.setSecret(secret);
        // 设备id、设备绑定状态
        device.setIotId(response.getDeviceId());
        save(device);
    }

    /**
     * 修改设备：先修改IoTDA平台上的设备名称，再修改本地设备信息。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDeviceInfo(DeviceDto dto) {
        if (dto == null || dto.getId() == null || StringUtils.isEmpty(dto.getIotId())) {
            throw new BaseException("设备参数不完整");
        }
        if (StringUtils.isEmpty(dto.getDeviceName())) {
            throw new BaseException("设备名称不能为空");
        }
        if (dto.getBindingLocation() == null || dto.getLocationType() == null) {
            throw new BaseException("设备接入位置不能为空");
        }
        if (dto.getLocationType() != 0 && dto.getLocationType() != 1) {
            throw new BaseException("设备类型不正确");
        }
        if (dto.getLocationType() == 1 && dto.getPhysicalLocationType() == null) {
            throw new BaseException("固定设备的物理位置类型不能为空");
        }

        Device currentDevice = getById(dto.getId());
        if (ObjectUtil.isEmpty(currentDevice)) {
            throw new BaseException("设备不存在");
        }
        if (!Objects.equals(currentDevice.getIotId(), dto.getIotId())) {
            throw new BaseException("设备ID与物联网设备ID不匹配");
        }

        long count = count(Wrappers.<Device>lambdaQuery()
                .ne(Device::getId, dto.getId())
                .eq(Device::getDeviceName, dto.getDeviceName()));
        if (count > 0) {
            throw new BaseException("设备名称已存在，请重新输入");
        }

        // 修改时排除当前设备，避免同一老人/位置重复绑定同一产品。
        count = count(Wrappers.<Device>lambdaQuery()
                .ne(Device::getId, dto.getId())
                .eq(Device::getProductKey, currentDevice.getProductKey())
                .eq(Device::getBindingLocation, dto.getBindingLocation())
                .eq(Device::getLocationType, dto.getLocationType())
                .eq(dto.getLocationType() == 1 && dto.getPhysicalLocationType() != null,
                        Device::getPhysicalLocationType, dto.getPhysicalLocationType()));
        if (count > 0) {
            throw new BaseException("该老人/位置已绑定该产品，请重新选择");
        }

        // IoTDA只支持修改设备名称等基础信息，产品和节点标识保持原值。
        UpdateDeviceRequest request = new UpdateDeviceRequest();
        request.setDeviceId(currentDevice.getIotId());
        UpdateDevice body = new UpdateDevice();
        body.setDeviceName(dto.getDeviceName());
        request.setBody(body);
        try {
            UpdateDeviceResponse response = ioTDAClient.updateDevice(request);
            if (response.getHttpStatusCode() < 200 || response.getHttpStatusCode() >= 300) {
                throw new BaseException("物联网接口 - 修改设备，调用失败");
            }
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            throw new BaseException("物联网接口 - 修改设备，调用失败");
        }

        Device device = BeanUtil.toBean(dto, Device.class);
        // IoTDA不允许通过修改接口变更这些字段，以本地原值为准，避免云端和本地数据不一致。
        device.setIotId(currentDevice.getIotId());
        device.setNodeId(currentDevice.getNodeId());
        device.setProductKey(currentDevice.getProductKey());
        device.setProductName(currentDevice.getProductName());
        device.setSecret(currentDevice.getSecret());
        if (dto.getLocationType() == 0) {
            device.setPhysicalLocationType(-1);
        }
        if (!updateById(device)) {
            throw new BaseException("本地设备信息修改失败");
        }
    }

    /**
     * 删除设备：先从IoTDA平台删除，再删除本地设备记录。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDeviceByIotId(String iotId) {
        if (StringUtils.isEmpty(iotId)) {
            throw new BaseException("设备ID不能为空");
        }

        Device device = getOne(Wrappers.<Device>lambdaQuery().eq(Device::getIotId, iotId));
        if (ObjectUtil.isEmpty(device)) {
            throw new BaseException("设备不存在");
        }

        DeleteDeviceRequest request = new DeleteDeviceRequest();
        request.setDeviceId(iotId);
        try {
            DeleteDeviceResponse response = ioTDAClient.deleteDevice(request);
            if (response.getHttpStatusCode() < 200 || response.getHttpStatusCode() >= 300) {
                throw new BaseException("物联网接口 - 删除设备，调用失败");
            }
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            throw new BaseException("物联网接口 - 删除设备，调用失败");
        }

        if (!removeById(device.getId())) {
            throw new BaseException("本地设备信息删除失败");
        }
    }

    @Override
    public DeviceDetailVo queryDeviceDetail(String iotId) {
        // 查询本地设备数据
        Device device = getOne(Wrappers.<Device>lambdaQuery().eq(Device::getIotId, iotId));
        if(ObjectUtil.isEmpty(device)) {
            return null;
        }
        // 调用华为云接口查询设备详情
        ShowDeviceRequest request = new ShowDeviceRequest();
        request.setDeviceId(iotId);
        ShowDeviceResponse response;
        try {
            response = ioTDAClient.showDevice(request);
        } catch (Exception e) {
            throw new BaseException("物联网接口 - 查询设备详情，调用失败");
        }
        // 属性拷贝
        DeviceDetailVo deviceVo = BeanUtil.toBean(device, DeviceDetailVo.class);
        deviceVo.setDeviceStatus(response.getStatus());
        String activeTimeStr = response.getActiveTime();
        // 日期转换
        if(StringUtils.isNotEmpty(activeTimeStr)) {
            // 把字符串转换为LocalDateTime
            LocalDateTime activeTime = LocalDateTimeUtil.parse(activeTimeStr, DatePattern.UTC_MS_PATTERN);
            // 日期时区转换
            deviceVo.setActiveTime(DateTimeZoneConverter.utcToShanghai(activeTime));
        }

        return deviceVo;
    }

    @Override
    public AjaxResult queryServiceProperties(String iotId) {

        ShowDeviceShadowRequest request = new ShowDeviceShadowRequest();
        request.setDeviceId(iotId);
        ShowDeviceShadowResponse response = ioTDAClient.showDeviceShadow(request);
        if(response.getHttpStatusCode() != 200) {
            throw new BaseException("物联网接口 - 查询设备影子，调用失败");
        }
        List<DeviceShadowData> shadow = response.getShadow();
        if(CollUtil.isEmpty(shadow)) {
            List<Object> emptyList = Collections.emptyList();
            return AjaxResult.success(emptyList);
        }
        // 获取上报数据的reported （参考返回的json数据）
        DeviceShadowProperties reported = shadow.get(0).getReported();
        // 把数据转换为JSONObject(map)，方便处理
        JSONObject jsonObject = JSONUtil.parseObj(reported.getProperties());
        // 遍历数据，封装到list中
        List<Map<String,Object>>  list = new ArrayList<>();
        // 事件上报时间
        String eventTimeStr = reported.getEventTime();
        // 把字符串转换为LocalDateTime
        LocalDateTime eventTimeLocalDateTime = LocalDateTimeUtil.parse(eventTimeStr, "yyyyMMdd'T'HHmmss'Z'");
        // 时区转换
        LocalDateTime eventTime = DateTimeZoneConverter.utcToShanghai(eventTimeLocalDateTime);

        // k:属性标识，v:属性值
        jsonObject.forEach((k,v) -> {
            Map<String,Object> map = new HashMap<>();
            map.put("functionId", k);
            map.put("value", v);
            map.put("eventTime", eventTime);
            list.add(map);
        });

        // 数据返回
        return AjaxResult.success(list);
    }

}
