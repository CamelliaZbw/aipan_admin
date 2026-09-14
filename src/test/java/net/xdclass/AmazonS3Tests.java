package net.xdclass;

import cn.hutool.core.date.DateUtil;
import com.amazonaws.HttpMethod;
import com.amazonaws.services.s3.AmazonS3Client;
import com.amazonaws.services.s3.model.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@SpringBootTest
@Slf4j
class AmazonS3Tests {
	@Autowired
	private AmazonS3Client amazonS3Client;

	//=====================bucket======================
	/**
	 * 判断bucket是否存在
	 */
	@Test
	public void bucketExists() {
		boolean exist = amazonS3Client.doesBucketExist("ai-pan");
		log.info("Bucket exists: " + exist);
	}

	/**
	 * 创建bucket
	 */
	@Test
	public void createBucket() {
		Bucket bucket = amazonS3Client.createBucket("ai-pan1");
		log.info("Bucket created: " + bucket.getName());
	}

	/**
	 * 删除bucket
	 */
	@Test
	public void deleteBucket() {
		amazonS3Client.deleteBucket("ai-pan1");
	}

	/**
	 * 获取所以bucket
	 */
	@Test
	public void listBuckets() {
		List<Bucket> buckets = amazonS3Client.listBuckets();
		for (Bucket bucket : buckets) {
			log.info("Bucket: " + bucket.getName());
		}
	}

	/**
	 * 获取bucket详情
	 */
	@Test
	public void detailbucket() {
		String bucketName = "ai-pan";
		Optional<Bucket>  bucketDetail = amazonS3Client.listBuckets().stream().filter(bucket -> bucket.getName().equals(bucketName)).findFirst();
		if (bucketDetail.isPresent()) {
			log.info("Bucket: " + bucketDetail.get());
		}else{
			log.info("Bucket not found");
		}
	}

	//=====================file======================
	/**
	 * 上传单个文件直接写入文本
	 */
	@Test
	public void uploadFile(){
		PutObjectResult putObject = amazonS3Client.putObject("ai-pan", "hello.txt", "hello world");
		log.info("PutObjectResult: " + putObject);
	}

	/**
	 * 上传单个文件 使用本地文件路径
	 */
	@Test
	public void uploadLocalFile(){
		File file = new File("D:\\ruoyi\\uploadPath\\avatar\\2026\\07\\11\\test.png");
		PutObjectResult putObject = amazonS3Client.putObject("ai-pan", "test.png", file);
		log.info("PutObjectResult: " + putObject);
	}

	/**
	 * 输入流格式上传文件
	 */
	@Test
	public void uploadLocalFileByInputStream(){
		try(FileInputStream inputStream = new FileInputStream("D:\\ruoyi\\uploadPath\\avatar\\2026\\07\\11\\test.png")){
			ObjectMetadata objectMetadata = new ObjectMetadata();
			objectMetadata.setContentType("image/png");
			PutObjectResult putObjectResult = amazonS3Client.putObject("ai-pan", "1.png", inputStream, objectMetadata);
			log.info("PutObjectResult: " + putObjectResult.getContentMd5());
		}catch (Exception e){
			e.printStackTrace();
		}
	}

	/**
	 * 获取文件
	 */
	@Test
	public void getFile(){
		try (FileOutputStream fileOutputStream = new FileOutputStream(
				"C:\\Users\\Camellia\\Desktop\\app\\project\\IdeaProject\\dcloud-aipan\\src\\main\\resources\\FileText\\hello.txt"
		)){
			S3Object object = amazonS3Client.getObject("ai-pan", "hello.txt");
			object.getObjectContent().transferTo(fileOutputStream);
		}catch (Exception e){
			e.printStackTrace();
		}
	}

	/**
	 * 删除文件
	 */
	@Test
	public void delFile() {
		amazonS3Client.deleteObject("ai-pan", "1.png");
	}

	/**
	 * 生成访问地址
	 */
	@Test
	public void getArr() {
		//预签名过期时间(ms)
		long PRE_SING_URL_TIME = 1000*60*60L;
		//将时间转为日期
		Date expireDate = DateUtil.offsetMillisecond(new Date(),(int) PRE_SING_URL_TIME);
		//创建生成预签名的方法 并设置过期日期和请求方法
		GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest("ai-pan", "test.png")
				.withExpiration(expireDate).withMethod(HttpMethod.GET);
		//生成对应的URL
		URL url = amazonS3Client.generatePresignedUrl(request);
		log.info("url: " + url);
	}
}
