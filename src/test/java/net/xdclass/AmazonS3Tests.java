package net.xdclass;

import cn.hutool.core.date.DateUtil;
import com.amazonaws.HttpMethod;
import com.amazonaws.services.s3.AmazonS3Client;
import com.amazonaws.services.s3.model.*;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.net.URL;
import java.util.*;
import java.util.stream.Collectors;

@SpringBootTest
@Slf4j
class AmazonS3Tests {
	@Resource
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

	//=====================大文件======================

	/**
	 * 第一步：测试初始化分片任务, 获取uploadId
	 * 如果初始化时有 uploadId，说明是断点续传，不能重新生成 uploadId
	 *
	 * 第三步：合并分片
	 * 用uploadId标识特定的分片上传事件，检查分片数量是否与预期一致，然后合并
	 * 其他步骤：获取已经上传的分片文件, 未上传完成，调用接口获取上传进度
	 */
	@Test
	public void testInitiateMultipartUploadTask() {
		String bucketname = "ai-pan";
		String objectkey = "/aa/test.txt";

		ObjectMetadata objectMetadata = new ObjectMetadata();
		objectMetadata.setContentType("text/plain");

		//初始化分片上传请求
		InitiateMultipartUploadRequest initReq = new InitiateMultipartUploadRequest(bucketname, objectkey, objectMetadata);

		//初始化分片上传任务
		InitiateMultipartUploadResult uploadResult = amazonS3Client.initiateMultipartUpload(initReq);
		String uploadId = uploadResult.getUploadId();
		log.info("uploadId: {}" , uploadId);
	}

	/**
	 * 第二步：测试初始化并生成多个预签名URL，返回给前端
	 * 获取多个分片上传地址，返回临时MinIO地址，前端直接上传到Minio里面
	 */
	@Test
	public void testGenePreSignedUrls(){
		String bucketname = "ai-pan";
		String objectkey = "/aa/test.txt";
		int chunkCount = 4;
		String uploadId = "NWVjYWUyY2UtYjhlOS00MWFiLThmMmEtNjFkMjUyNjhkNjUxLjdjMDVkNzRlLTc3MTUtNDExNS05MjM2LTY2ZGZlZmYwMGU5Zg";

		//存储url签名地址
		List<String> preSignedUrls = new ArrayList<>(chunkCount);
		for(int i =1 ; i<=4 ; i++){
			//配置过期时间
			Date expireTime = DateUtil.offsetMillisecond(new Date(), 1000 * 60 * 60);

			//创建生成预签名地址的请求
			GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(bucketname, objectkey)
					.withExpiration(expireTime).withMethod(HttpMethod.PUT);

			request.addRequestParameter("uploadId", uploadId);
			request.addRequestParameter("partNumber", String.valueOf(i));

			URL url = amazonS3Client.generatePresignedUrl(request);
			preSignedUrls.add(url.toString());
			log.info("url:{}",url);
		}
	}

	@Test
	public void testMergeChunks(){
		String bucketname = "ai-pan";
		String objectkey = "/aa/test.txt";
		String uploadId = "NWVjYWUyY2UtYjhlOS00MWFiLThmMmEtNjFkMjUyNjhkNjUxLjdjMDVkNzRlLTc3MTUtNDExNS05MjM2LTY2ZGZlZmYwMGU5Zg";
		int chunkCount = 4;

		//创建合并分片请求
		ListPartsRequest request = new ListPartsRequest(bucketname, objectkey, uploadId);
		//获取分片列表
		PartListing partListing = amazonS3Client.listParts(request);
		List<PartSummary> parts = partListing.getParts();

		if(parts.size()!=chunkCount){
			throw new RuntimeException("分片数量不一致");
		}

		//创建完成分片上传请求 进行合并
		CompleteMultipartUploadRequest completeRequest = new CompleteMultipartUploadRequest()
				.withBucketName(bucketname)
				.withKey(objectkey)
				.withUploadId(uploadId)
				.withPartETags(parts.stream()
						.map(part ->
								new PartETag(part.getPartNumber(), part.getETag()))
						.collect(Collectors.toList()));
		//执行合并分片上传
		CompleteMultipartUploadResult completeMultipartUploadResult = amazonS3Client.completeMultipartUpload(completeRequest);
	}

	@Test
	public void testGetUploadProgress(){
		String bucketname = "ai-pan";
		String objectkey = "/aa/test.txt";
		String uploadId = "NWVjYWUyY2UtYjhlOS00MWFiLThmMmEtNjFkMjUyNjhkNjUxLjdjMDVkNzRlLTc3MTUtNDExNS05MjM2LTY2ZGZlZmYwMGU5Zg";

		//判断文件是否已经上传完成
		boolean doesObjectExist = amazonS3Client.doesObjectExist(bucketname, objectkey);

		if(!doesObjectExist){
			//文件未上传完成，获取已上传的分片
			ListPartsRequest request = new ListPartsRequest(bucketname, objectkey, uploadId);
			PartListing partListing = amazonS3Client.listParts(request);
			List<PartSummary> parts = partListing.getParts();

			//返回结果，文件未上传完成，获取已上传的分片
			Map<String , Object> result = new HashMap<>(2);
			result.put("finished", false);
			result.put("existsParts",parts);
		}

	}
}
