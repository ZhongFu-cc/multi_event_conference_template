package tw.com.conference.convert;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import tw.com.conference.pojo.DTO.LegacyMemberActivateDTO;
import tw.com.conference.pojo.DTO.addEntityDTO.AddMemberDTO;
import tw.com.conference.pojo.VO.LegacyMemberActivateVO;
import tw.com.conference.pojo.entity.LegacyMember;
import tw.com.conference.pojo.excelPojo.LegacyMemberExcel;

@Mapper(componentModel = "spring")
public interface LegacyMemberConvert {

	LegacyMember excelToEntity(LegacyMemberExcel legacyMemberExcel);

	LegacyMemberActivateVO entityToActivateVO(LegacyMember legacyMember);

	/**
	 * 啟用資料轉成一般註冊DTO，身分證字號 與 E-Mail 需另外由往年資料帶入
	 */
	@Mapping(target = "idCard", ignore = true)
	@Mapping(target = "email", ignore = true)
	@Mapping(target = "verificationKey", ignore = true)
	@Mapping(target = "verificationCode", ignore = true)
	AddMemberDTO activateDTOToAddMemberDTO(LegacyMemberActivateDTO legacyMemberActivateDTO);

}
