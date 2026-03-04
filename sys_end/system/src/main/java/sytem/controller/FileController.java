package sytem.controller;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.lang.Dict;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.StrUtil;
import com.example.common.Result;
import org.apache.commons.io.FileUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.ResourceUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.net.URLEncoder;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.apache.http.client.methods.RequestBuilder.put;

/**
 * 文件接口
 */
@RestController
@RequestMapping("/files")
public class FileController {

    /**
     * 上传文件
     */
    public static final String filePath = "/Users/zhangqiang/java_pro/2024/0041-仿淘宝/cloud-vue-template/tm-system/src/main/resources/static/files";

    /**
     * 文件上传
     */
    @PostMapping("/upload")
    public Result upload(MultipartFile file) {
        String fileName = null;
        try {
            String fileExt = file.getOriginalFilename().substring(file.getOriginalFilename().lastIndexOf(".") + 1);
            File path = new File(ResourceUtils.getURL("classpath:static").getPath());
            if (!path.exists()) {
                path = new File("");
            }
            File upload = new File(path.getAbsolutePath(), "/upload/");
            if (!upload.exists()) {
                upload.mkdirs();
            }
            fileName = System.currentTimeMillis() + "." + fileExt;
            File dest = new File(upload.getAbsolutePath() + "/" + fileName);
            File dest2 = new File(filePath + fileName);
            if (!dest2.exists()) {
                dest2.createNewFile();
            }

            file.transferTo(dest);


            // 创建文件输入流
            FileInputStream inputStream = new FileInputStream(dest);
            // 创建文件输出流
            FileOutputStream outputStream = new FileOutputStream(dest2);

            // 缓冲区大小为 1KB
            byte[] buffer = new byte[1024];
            int bytesRead;

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                // 从输入流读取数据并写入输出流
                outputStream.write(buffer, 0, bytesRead);
            }
            // 关闭输入流和输出流
            inputStream.close();
            outputStream.close();
        } catch (IOException e) {
            System.out.println("文件复制失败，请检查路径是否正确！");
        }
        return Result.success(fileName);

    }


}
